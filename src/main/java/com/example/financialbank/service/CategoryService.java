package com.example.financialbank.service;

import com.example.financialbank.dto.request.SaveCategoryDTO;
import com.example.financialbank.dto.response.CategoryView;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.EventType;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.Category;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.CategoryRepository;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    // Folga para categorias próprias sem virar uma lista que ninguém consegue usar no formulário.
    static final int MAX_CATEGORIES = 30;
    private static final String NOME_EM_USO = "Já existe uma categoria com esse nome.";

    private final CategoryRepository categoryRepository;
    private final ExpenseEntryRepository expenseRepository;
    private final UserRepository userRepository;
    private final EventPublisher events;
    private final Clock clock;

    public CategoryService(CategoryRepository categoryRepository, ExpenseEntryRepository expenseRepository,
                           UserRepository userRepository, EventPublisher events, Clock clock) {
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.events = events;
        this.clock = clock;
    }

    public List<CategoryView> list(User user) {
        return categoryRepository.findByUserIdOrderByIdAsc(user.getId()).stream().map(CategoryView::of).toList();
    }

    // Chamado no cadastro, na mesma transação: conta criada sempre sai com as categorias padrão.
    @Transactional
    public void createDefaults(User newUser) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Category> defaults = DefaultCategories.ALL.stream().map(d -> {
            Category c = new Category();
            c.setUser(newUser);
            c.setName(d.name());
            c.setColor(d.color());
            c.setIcon(d.icon());
            c.setCreatedAt(now);
            return c;
        }).toList();
        categoryRepository.saveAll(defaults);
    }

    @Transactional
    public CategoryView create(User user, SaveCategoryDTO dto) {
        if (categoryRepository.countByUserId(user.getId()) >= MAX_CATEGORIES) {
            throw new BusinessException("Limite de " + MAX_CATEGORIES + " categorias atingido. Apague uma que não usa mais.");
        }
        Category category = new Category();
        category.setUser(userRepository.getReferenceById(user.getId()));
        category.setCreatedAt(LocalDateTime.now(clock));
        apply(category, dto);
        return CategoryView.of(saveCheckingName(category));
    }

    @Transactional
    public CategoryView update(User user, Long id, SaveCategoryDTO dto) {
        Category category = findOwned(user.getId(), id);
        apply(category, dto);
        return CategoryView.of(saveCheckingName(category));
    }

    // Os gastos da categoria apagada vão para "moveTo" ou, sem ele, ficam sem categoria
    // (ON DELETE SET NULL no banco).
    @Transactional
    public void delete(User user, Long id, Long moveToId) {
        Category category = findOwned(user.getId(), id);
        if (moveToId != null) {
            if (Objects.equals(moveToId, id)) {
                throw new BusinessException("Escolha outra categoria para receber os gastos.");
            }
            Category target = findOwned(user.getId(), moveToId);
            categoryRepository.moveExpenses(user.getId(), category, target);
        }
        categoryRepository.delete(category);
        // Vários gastos mudaram de categoria (ou ficaram sem) de uma vez, sem evento por gasto.
        events.publish(EventType.CATEGORIES_CHANGED, user.getId(),
            Map.of("deletedCategoryId", id, "movedTo", moveToId == null ? 0L : moveToId));
    }

    public Category findOwned(Long userId, Long id) {
        return categoryRepository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new EntityNotFoundException("Categoria não encontrada."));
    }

    // Sugestão para o formulário de gasto, em ordem de confiança:
    //  1. a categoria que a pessoa mais usou para essa mesma descrição;
    //  2. a mais usada para descrições que começam com a mesma palavra ("uber centro", "uber casa");
    //  3. as palavras-chave das categorias padrão, se ela ainda tiver a categoria com esse nome.
    // As comparações no banco já ignoram maiúscula e acento (collation da tabela).
    public Optional<CategoryView> suggest(User user, String description) {
        String text = description == null ? "" : description.trim();
        if (text.length() < 2) return Optional.empty();
        Long userId = user.getId();

        Optional<Long> fromHistory = first(expenseRepository.mostUsedCategoryForDescription(userId, text, PageRequest.of(0, 1)));
        if (fromHistory.isEmpty()) {
            String firstWord = normalize(text).split(" ")[0];
            if (firstWord.length() >= 3) {
                fromHistory = first(expenseRepository.mostUsedCategoryForPrefix(
                    userId, escapeLike(firstWord) + "%", PageRequest.of(0, 1)));
            }
        }
        if (fromHistory.isPresent()) {
            return categoryRepository.findByIdAndUserId(fromHistory.get(), userId).map(CategoryView::of);
        }

        List<String> words = List.of(normalize(text).split(" "));
        return DefaultCategories.ALL.stream()
            .filter(d -> d.keywords().stream().anyMatch(words::contains))
            .findFirst()
            .flatMap(d -> categoryRepository.findByUserIdOrderByIdAsc(userId).stream()
                .filter(c -> normalize(c.getName()).equals(normalize(d.name())))
                .findFirst())
            .map(CategoryView::of);
    }

    // Minúsculas, sem acento e só letras/números separados por um espaço.
    static String normalize(String text) {
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Optional<Long> first(List<Long> ids) {
        return ids.isEmpty() ? Optional.empty() : Optional.of(ids.getFirst());
    }

    private static void apply(Category category, SaveCategoryDTO dto) {
        category.setName(dto.name().trim());
        category.setColor(dto.color().toUpperCase(Locale.ROOT));
        category.setIcon(dto.icon());
    }

    // O índice único (pessoa, nome) é quem garante: também cobre "Saude" x "Saúde" e dois
    // cadastros iguais ao mesmo tempo.
    private Category saveCheckingName(Category category) {
        try {
            return categoryRepository.saveAndFlush(category);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(NOME_EM_USO);
        }
    }
}
