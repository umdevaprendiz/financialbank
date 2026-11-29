package com.example.financialbank.service;

import com.example.financialbank.dto.request.ExpenseFilter;
import com.example.financialbank.dto.request.SaveExpenseDTO;
import com.example.financialbank.dto.response.DailyTotalView;
import com.example.financialbank.dto.response.ExpenseView;
import com.example.financialbank.dto.response.MonthSummaryView;
import com.example.financialbank.dto.response.PageView;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.EventType;
import com.example.financialbank.events.ExpenseChanged;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.Category;
import com.example.financialbank.model.ExpenseEntry;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.ExpenseSpecifications;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ExpenseService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    // Lançar gasto de anos atrás não ajuda ninguém a controlar o mês e vira erro de digitação.
    static final int MAX_YEARS_BACK = 5;
    static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("dateCreation"), Sort.Order.desc("id"));

    private final ExpenseEntryRepository expenseRepository;
    private final UserRepository userRepository;
    private final IncomeService incomeService;
    private final CategoryService categoryService;
    private final EventPublisher events;
    private final Clock clock;

    public ExpenseService(ExpenseEntryRepository expenseRepository, UserRepository userRepository,
                          IncomeService incomeService, CategoryService categoryService, EventPublisher events,
                          Clock clock) {
        this.expenseRepository = expenseRepository;
        this.userRepository = userRepository;
        this.incomeService = incomeService;
        this.categoryService = categoryService;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ExpenseView addExpense(User user, SaveExpenseDTO dto) {
        ExpenseEntry entry = new ExpenseEntry();
        // Referência pelo id: o User da sessão é uma cópia fora do contexto do JPA.
        entry.setUser(userRepository.getReferenceById(user.getId()));
        entry.setDateCreation(dateFor(dto.date(), null));
        apply(user, entry, dto);
        ExpenseEntry saved = expenseRepository.save(entry);
        events.publish(EventType.EXPENSE_CREATED, user.getId(), new ExpenseChanged(
            saved.getId(), saved.getAmount(), categoryIdOf(saved), saved.getDateCreation(), null, null, null));
        return ExpenseView.of(saved);
    }

    @Transactional
    public ExpenseView updateExpense(User user, Long id, SaveExpenseDTO dto) {
        ExpenseEntry entry = findOwned(user, id);
        BigDecimal previousAmount = entry.getAmount();
        Long previousCategory = categoryIdOf(entry);
        LocalDateTime previousDate = entry.getDateCreation();
        entry.setDateCreation(dateFor(dto.date(), entry.getDateCreation()));
        apply(user, entry, dto);
        events.publish(EventType.EXPENSE_UPDATED, user.getId(), new ExpenseChanged(
            entry.getId(), entry.getAmount(), categoryIdOf(entry), entry.getDateCreation(),
            previousAmount, previousCategory, previousDate));
        return ExpenseView.of(entry);
    }

    @Transactional
    public void deleteExpense(User user, Long id) {
        ExpenseEntry entry = findOwned(user, id);
        expenseRepository.delete(entry);
        events.publish(EventType.EXPENSE_DELETED, user.getId(), new ExpenseChanged(
            entry.getId(), null, null, null, entry.getAmount(), categoryIdOf(entry), entry.getDateCreation()));
    }

    private static Long categoryIdOf(ExpenseEntry entry) {
        return entry.getCategory() == null ? null : entry.getCategory().getId();
    }

    public PageView<ExpenseView> getHistory(User user, ExpenseFilter filter, int page, int size) {
        if (page < 0) throw new BusinessException("Página inválida.");
        if (size < 1 || size > MAX_PAGE_SIZE) throw new BusinessException("Tamanho de página entre 1 e " + MAX_PAGE_SIZE + ".");
        PageRequest pageable = PageRequest.of(page, size, NEWEST_FIRST);
        return PageView.of(expenseRepository.findAll(ExpenseSpecifications.forUser(user.getId(), filter), pageable)
            .map(ExpenseView::of));
    }

    public MonthSummaryView getSummary(User user, YearMonth month) {
        Long userId = user.getId();
        BigDecimal income = incomeService.getIncome(user);
        LocalDate today = LocalDate.now(clock);
        boolean current = month.equals(YearMonth.from(today));

        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime previousStart = month.minusMonths(1).atDay(1).atStartOfDay();

        BigDecimal total = expenseRepository.sumAmount(userId, start, end);
        BigDecimal previousTotal = expenseRepository.sumAmount(userId, previousStart, start);

        // Mês atual: conta só os dias que já passaram (inclusive hoje). Mês futuro: nenhum.
        int daysInMonth = month.lengthOfMonth();
        int daysElapsed = current ? today.getDayOfMonth()
            : month.isAfter(YearMonth.from(today)) ? 0 : daysInMonth;
        BigDecimal dailyAverage = daysElapsed == 0 ? BigDecimal.ZERO
            : total.divide(BigDecimal.valueOf(daysElapsed), 2, RoundingMode.HALF_UP);
        BigDecimal projected = current
            ? total.multiply(BigDecimal.valueOf(daysInMonth)).divide(BigDecimal.valueOf(daysElapsed), 2, RoundingMode.HALF_UP)
            : null;

        return new MonthSummaryView(
            month.toString(),
            current,
            income,
            total,
            income.subtract(total),
            percentOf(total, income),
            expenseRepository.countInPeriod(userId, start, end),
            expenseRepository.sumNotWorthIt(userId, start, end),
            expenseRepository.countNotWorthIt(userId, start, end),
            previousTotal,
            percentOf(total.subtract(previousTotal), previousTotal),
            dailyAverage,
            projected,
            current ? daysInMonth - daysElapsed + 1 : 0,
            expenseRepository.sumByPaymentMethod(userId, start, end),
            expenseRepository.sumByCategory(userId, start, end),
            fillDays(month.atDay(1), daysElapsed, expenseRepository.sumByDay(userId, start, end)));
    }

    // part / whole em %, com 2 casas. Sem base (0), devolve 0 em vez de dividir por zero.
    static BigDecimal percentOf(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) return BigDecimal.ZERO;
        return part.multiply(HUNDRED).divide(whole, 2, RoundingMode.HALF_UP);
    }

    // Um item por dia, com zero nos dias sem gasto: o gráfico não precisa adivinhar buracos.
    static List<DailyTotalView> fillDays(LocalDate first, int days, List<DailyTotalView> withSpending) {
        Map<LocalDate, BigDecimal> byDate = withSpending.stream()
            .collect(Collectors.toMap(DailyTotalView::date, DailyTotalView::total, BigDecimal::add));
        List<DailyTotalView> result = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = first.plusDays(i);
            result.add(new DailyTotalView(date, byDate.getOrDefault(date, BigDecimal.ZERO)));
        }
        return result;
    }

    // Gasto de outra pessoa responde igual a gasto inexistente: 404, sem confirmar que o id existe.
    private ExpenseEntry findOwned(User user, Long id) {
        return expenseRepository.findByIdAndUserId(id, user.getId())
            .orElseThrow(() -> new EntityNotFoundException("Gasto não encontrado."));
    }

    private void apply(User user, ExpenseEntry entry, SaveExpenseDTO dto) {
        entry.setAmount(dto.amount());
        entry.setPaymentMethod(dto.paymentMethod());
        entry.setDescription(blankToNull(dto.description()));
        entry.setWorthIt(dto.worthIt());
        entry.setReason(blankToNull(dto.reason()));
        entry.setCategory(dto.categoryId() == null ? null : categoryFor(user, dto.categoryId()));
    }

    private Category categoryFor(User user, Long categoryId) {
        try {
            return categoryService.findOwned(user.getId(), categoryId);
        } catch (EntityNotFoundException e) {
            // É um campo do corpo, não a rota: 400, e sem dizer se a categoria existe para outra pessoa.
            throw new BusinessException("Categoria inválida.");
        }
    }

    // Sem data: agora. Com data: aquele dia, mantendo o horário que o gasto já tinha (edição)
    // ou o horário atual (lançamento), para a ordem do histórico continuar fazendo sentido.
    // Microssegundos: a precisão da coluna DATETIME(6). Assim a resposta mostra a mesma
    // data que a listagem vai mostrar depois.
    private LocalDateTime dateFor(LocalDate date, LocalDateTime previous) {
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
        if (date == null) return previous != null ? previous : now;
        LocalDate today = now.toLocalDate();
        if (date.isAfter(today)) {
            throw new BusinessException("A data do gasto não pode ser no futuro.");
        }
        if (date.isBefore(today.minusYears(MAX_YEARS_BACK))) {
            throw new BusinessException("Data antiga demais (limite de " + MAX_YEARS_BACK + " anos).");
        }
        if (previous != null && previous.toLocalDate().equals(date)) return previous;
        LocalTime time = previous != null ? previous.toLocalTime() : now.toLocalTime();
        return date.atTime(time);
    }

    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
