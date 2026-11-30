package com.example.financialbank.service;

import com.example.financialbank.dto.request.UpdateProfileDTO;
import com.example.financialbank.dto.response.CategoryView;
import com.example.financialbank.dto.response.DataExportView;
import com.example.financialbank.dto.response.MonthSummaryRecordView;
import com.example.financialbank.dto.response.UserView;
import com.example.financialbank.events.OutboxRepository;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.BudgetRepository;
import com.example.financialbank.repository.CategoryRepository;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.MonthSummaryRepository;
import com.example.financialbank.repository.NotificationRepository;
import com.example.financialbank.repository.RecurringExpenseRepository;
import com.example.financialbank.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

import static com.example.financialbank.validation.StrongPasswordValidator.exceedsMaxBytes;

// Ações da pessoa sobre a própria conta: perfil, cópia dos dados e exclusão (LGPD).
// Sempre pelo id da sessão, recarregando do banco: o User da sessão é uma cópia
// desserializada e pode estar desatualizado.
@Service
@Transactional(readOnly = true)
public class AccountService {

    private final UserRepository userRepository;
    private final ExpenseEntryRepository expenseRepository;
    private final CategoryRepository categoryRepository;
    private final BudgetRepository budgetRepository;
    private final NotificationRepository notificationRepository;
    private final RecurringExpenseRepository recurringRepository;
    private final MonthSummaryRepository monthSummaryRepository;
    private final OutboxRepository outboxRepository;
    private final IncomeService incomeService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AccountService(UserRepository userRepository, ExpenseEntryRepository expenseRepository,
                          CategoryRepository categoryRepository, BudgetRepository budgetRepository,
                          NotificationRepository notificationRepository, RecurringExpenseRepository recurringRepository,
                          MonthSummaryRepository monthSummaryRepository, OutboxRepository outboxRepository,
                          IncomeService incomeService, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.budgetRepository = budgetRepository;
        this.notificationRepository = notificationRepository;
        this.recurringRepository = recurringRepository;
        this.monthSummaryRepository = monthSummaryRepository;
        this.outboxRepository = outboxRepository;
        this.incomeService = incomeService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public UserView get(Long userId) {
        return UserView.of(load(userId));
    }

    @Transactional
    public UserView updateProfile(Long userId, UpdateProfileDTO dto) {
        User user = load(userId);
        user.setNome(dto.nome().trim());
        user.setAvatar(dto.avatar());
        user.setAtualizadoEm(LocalDateTime.now(clock));
        return UserView.of(user);
    }

    // Apaga a conta e, em cascata no banco, gastos, renda, categorias, orçamentos, recorrentes,
    // avisos e resumos; os eventos do outbox saem à parte. Devolve o e-mail para o controller
    // derrubar as sessões abertas (elas ficam indexadas por ele).
    @Transactional
    public String deleteAccount(Long userId, String password) {
        User user = load(userId);
        if (exceedsMaxBytes(password) || !passwordEncoder.matches(password, user.getSenha())) {
            throw new BusinessException("Senha incorreta.");
        }
        String email = user.getEmail();
        userRepository.delete(user);
        outboxRepository.deleteByUserId(userId);
        return email;
    }

    public DataExportView export(Long userId) {
        User user = load(userId);
        return new DataExportView(
            LocalDateTime.now(clock),
            new DataExportView.Profile(user.getNome(), user.getEmail(), user.getDataNascimento(),
                user.getAtualizadoEm(), user.getTermosAceitosEm(), user.getAvatar()),
            incomeService.getIncome(user),
            categoryRepository.findByUserIdOrderByIdAsc(userId).stream().map(CategoryView::of).toList(),
            expenseRepository.findByUserIdOrderByDateCreationAscIdAsc(userId).stream()
                .map(e -> new DataExportView.Expense(e.getId(), e.getDateCreation(), e.getAmount(), e.getPaymentMethod(),
                    e.getCategory() == null ? null : e.getCategory().getName(),
                    e.getDescription(), e.getWorthIt(), e.getReason()))
                .toList(),
            budgetRepository.findByUserIdOrderByCategoryIdAsc(userId).stream()
                .map(b -> new DataExportView.Budget(b.getCategory().getName(), b.getMonthlyLimit()))
                .toList(),
            recurringRepository.findByUserIdOrderByDayOfMonthAscIdAsc(userId).stream()
                .map(r -> new DataExportView.Recurring(r.getDescription(), r.getAmount(), r.getPaymentMethod(),
                    r.getCategory() == null ? null : r.getCategory().getName(), r.getDayOfMonth(),
                    r.getRemindDaysBefore(), r.isActive()))
                .toList(),
            monthSummaryRepository.findByUserIdOrderByMonthDesc(userId, Pageable.unpaged()).stream()
                .map(MonthSummaryRecordView::of)
                .toList(),
            notificationRepository.findByUserIdOrderByIdAsc(userId).stream()
                .map(n -> new DataExportView.Notification(n.getCreatedAt(), n.getType(), n.getTitle(), n.getBody(),
                    n.getReadAt() != null))
                .toList());
    }

    private User load(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
    }
}
