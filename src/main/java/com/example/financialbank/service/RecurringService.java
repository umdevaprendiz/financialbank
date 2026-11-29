package com.example.financialbank.service;

import com.example.financialbank.dto.request.SaveExpenseDTO;
import com.example.financialbank.dto.request.SaveRecurringDTO;
import com.example.financialbank.dto.response.CategoryView;
import com.example.financialbank.dto.response.RecurringView;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.RecurringExpense;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.RecurringExpenseRepository;
import com.example.financialbank.repository.UserRepository;
import com.example.financialbank.util.Money;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

// Gastos recorrentes: cadastro e o agendador diário que lança no vencimento e lembra antes.
@Service
@Transactional(readOnly = true)
public class RecurringService {

    private static final Logger log = LoggerFactory.getLogger(RecurringService.class);
    static final int MAX_PER_USER = 50;
    public static final String REASON = "Gasto recorrente";

    private final RecurringExpenseRepository repository;
    private final UserRepository users;
    private final CategoryService categories;
    private final ExpenseService expenses;
    private final NotificationService notifications;
    private final TransactionTemplate tx;
    private final Clock clock;

    public RecurringService(RecurringExpenseRepository repository, UserRepository users, CategoryService categories,
                            ExpenseService expenses, NotificationService notifications,
                            PlatformTransactionManager txManager, Clock clock) {
        this.repository = repository;
        this.users = users;
        this.categories = categories;
        this.expenses = expenses;
        this.notifications = notifications;
        // Transação nova para cada recorrente (o agendador em si roda sem transação).
        this.tx = new TransactionTemplate(txManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    public List<RecurringView> list(User user) {
        return repository.findByUserIdOrderByDayOfMonthAscIdAsc(user.getId()).stream().map(this::view).toList();
    }

    // Não lança para trás: se o vencimento deste mês já passou (ou é hoje), o primeiro
    // lançamento automático é no mês que vem. O gasto de hoje a pessoa lança na mão.
    @Transactional
    public RecurringView create(User user, SaveRecurringDTO dto) {
        if (repository.findByUserIdOrderByDayOfMonthAscIdAsc(user.getId()).size() >= MAX_PER_USER) {
            throw new BusinessException("Limite de " + MAX_PER_USER + " gastos recorrentes atingido.");
        }
        RecurringExpense r = new RecurringExpense();
        r.setUser(users.getReferenceById(user.getId()));
        r.setCreatedAt(LocalDateTime.now(clock));
        apply(user, r, dto);
        YearMonth month = YearMonth.now(clock);
        if (!r.dueDateIn(month).isAfter(LocalDate.now(clock))) {
            r.setLastPostedMonth(month.toString());
        }
        return view(repository.save(r));
    }

    @Transactional
    public RecurringView update(User user, Long id, SaveRecurringDTO dto) {
        RecurringExpense r = findOwned(user, id);
        apply(user, r, dto);
        return view(r);
    }

    @Transactional
    public void delete(User user, Long id) {
        repository.delete(findOwned(user, id));
    }

    // Todo dia logo depois da meia-noite (fuso do app) e uma vez na subida da API, para
    // recuperar o que venceu enquanto ela estava fora do ar.
    @Scheduled(cron = "${app.recurring.cron:0 5 0 * * *}", zone = "${app.time-zone}")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void scheduledRun() {
        runDaily(LocalDate.now(clock));
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void catchUpOnStartup() {
        try {
            runDaily(LocalDate.now(clock));
        } catch (RuntimeException e) {
            log.warn("Falha ao processar gastos recorrentes na subida", e);
        }
    }

    // Devolve quantos gastos foram lançados. Cada recorrente roda na própria transação:
    // um com problema não impede os outros.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int runDaily(LocalDate today) {
        YearMonth month = YearMonth.from(today);
        int posted = 0;
        for (RecurringExpense r : repository.findByActiveTrue()) {
            try {
                if (!r.postedIn(month) && !r.dueDateIn(month).isAfter(today)) {
                    if (Boolean.TRUE.equals(tx.execute(status -> post(r.getId(), month)))) posted++;
                } else {
                    tx.executeWithoutResult(status -> remind(r, today));
                }
            } catch (RuntimeException e) {
                log.warn("Falha no gasto recorrente {}", r.getId(), e);
            }
        }
        return posted;
    }

    private boolean post(Long id, YearMonth month) {
        // Só quem consegue "reservar" o mês lança (evita lançamento duplo).
        if (repository.claimMonth(id, month.toString()) == 0) return false;
        RecurringExpense r = repository.findById(id).orElseThrow();
        User owner = new User();
        owner.setId(r.getUser().getId());
        LocalDate due = r.dueDateIn(month);
        expenses.addExpense(owner, new SaveExpenseDTO(r.getAmount(), r.getPaymentMethod(), r.getDescription(), null,
            REASON, r.getCategory() == null ? null : r.getCategory().getId(), due));
        notifications.notify(owner.getId(), NotificationService.RECURRING_POSTED,
            "Lançamos " + r.getDescription(),
            Money.brl(r.getAmount()) + " entrou como gasto do dia " + due.getDayOfMonth() + ". Dá para editar se o valor mudou.",
            "/financas", "recurring-posted:" + id + ":" + month);
        return true;
    }

    private void remind(RecurringExpense r, LocalDate today) {
        if (r.getRemindDaysBefore() <= 0) return;
        LocalDate due = nextDueDate(r, today);
        long days = ChronoUnit.DAYS.between(today, due);
        if (days < 1 || days > r.getRemindDaysBefore()) return;
        notifications.notify(r.getUser().getId(), NotificationService.RECURRING_REMINDER,
            r.getDescription() + " vence em " + days + (days == 1 ? " dia" : " dias"),
            Money.brl(r.getAmount()) + " no dia " + due.getDayOfMonth() + ". O gasto é lançado sozinho no vencimento.",
            "/recorrentes", "recurring-reminder:" + r.getId() + ":" + YearMonth.from(due));
    }

    private LocalDate nextDueDate(RecurringExpense r, LocalDate today) {
        YearMonth month = YearMonth.from(today);
        return r.postedIn(month) ? r.dueDateIn(month.plusMonths(1)) : r.dueDateIn(month);
    }

    private RecurringExpense findOwned(User user, Long id) {
        return repository.findByIdAndUserId(id, user.getId())
            .orElseThrow(() -> new EntityNotFoundException("Gasto recorrente não encontrado."));
    }

    private void apply(User user, RecurringExpense r, SaveRecurringDTO dto) {
        r.setDescription(dto.description().trim());
        r.setAmount(dto.amount());
        r.setPaymentMethod(dto.paymentMethod());
        r.setDayOfMonth(dto.dayOfMonth());
        r.setRemindDaysBefore(dto.remindDaysBefore());
        r.setActive(dto.active());
        if (dto.categoryId() == null) {
            r.setCategory(null);
        } else {
            try {
                r.setCategory(categories.findOwned(user.getId(), dto.categoryId()));
            } catch (EntityNotFoundException e) {
                throw new BusinessException("Categoria inválida.");
            }
        }
    }

    private RecurringView view(RecurringExpense r) {
        LocalDate today = LocalDate.now(clock);
        return new RecurringView(r.getId(), r.getDescription(), r.getAmount(), r.getPaymentMethod(),
            CategoryView.of(r.getCategory()), r.getDayOfMonth(), r.getRemindDaysBefore(), r.isActive(),
            r.postedIn(YearMonth.from(today)), r.isActive() ? nextDueDate(r, today) : null);
    }
}
