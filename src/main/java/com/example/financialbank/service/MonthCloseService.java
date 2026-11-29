package com.example.financialbank.service;

import com.example.financialbank.dto.response.MonthSummaryRecordView;
import com.example.financialbank.dto.response.SpendingByCategoryView;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.EventType;
import com.example.financialbank.model.IncomeSetting;
import com.example.financialbank.model.MonthSummary;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.IncomeSettingRepository;
import com.example.financialbank.repository.MonthSummaryRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

// Fechamento do mês: na virada, guarda um resumo de cada pessoa que gastou no mês que
// acabou e publica month.closed (o MonthClosedNotifier transforma em notificação).
@Service
@Transactional(readOnly = true)
public class MonthCloseService {

    private static final Logger log = LoggerFactory.getLogger(MonthCloseService.class);

    private final MonthSummaryRepository summaries;
    private final ExpenseEntryRepository expenses;
    private final IncomeSettingRepository incomes;
    private final EventPublisher events;
    private final TransactionTemplate tx;
    private final Clock clock;

    public MonthCloseService(MonthSummaryRepository summaries, ExpenseEntryRepository expenses,
                             IncomeSettingRepository incomes, EventPublisher events,
                             PlatformTransactionManager txManager, Clock clock) {
        this.summaries = summaries;
        this.expenses = expenses;
        this.incomes = incomes;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    public List<MonthSummaryRecordView> list(User user) {
        return summaries.findByUserIdOrderByMonthDesc(user.getId(), PageRequest.of(0, 24)).stream()
            .map(MonthSummaryRecordView::of).toList();
    }

    public MonthSummaryRecordView get(User user, YearMonth month) {
        return summaries.findByUserIdAndMonth(user.getId(), month.toString()).map(MonthSummaryRecordView::of)
            .orElseThrow(() -> new EntityNotFoundException("Esse mês ainda não tem fechamento."));
    }

    // Dia 1, logo depois da meia-noite (fuso do app). Na subida também, caso a API estivesse
    // fora do ar na virada.
    @Scheduled(cron = "${app.month-close.cron:0 15 0 1 * *}", zone = "${app.time-zone}")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void scheduledClose() {
        closeMonth(YearMonth.now(clock).minusMonths(1));
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void catchUpOnStartup() {
        try {
            closeMonth(YearMonth.now(clock).minusMonths(1));
        } catch (RuntimeException e) {
            log.warn("Falha ao fechar o mês na subida", e);
        }
    }

    // Devolve quantos resumos foram criados. Uma transação por pessoa.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int closeMonth(YearMonth month) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        int created = 0;
        for (Long userId : summaries.usersWithoutSummary(start, end, month.toString())) {
            try {
                if (Boolean.TRUE.equals(tx.execute(status -> close(userId, month)))) created++;
            } catch (DataIntegrityViolationException e) {
                // Outra instância fechou o mesmo mês ao mesmo tempo: o índice único segurou.
                log.debug("Mês {} do usuário {} já fechado", month, userId);
            }
        }
        if (created > 0) log.info("Mês {} fechado para {} pessoa(s)", month, created);
        return created;
    }

    private boolean close(Long userId, YearMonth month) {
        if (summaries.findByUserIdAndMonth(userId, month.toString()).isPresent()) return false;
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        List<SpendingByCategoryView> byCategory = expenses.sumByCategory(userId, start, end);
        SpendingByCategoryView top = byCategory.stream().filter(c -> c.categoryId() != null).findFirst().orElse(null);

        MonthSummary s = new MonthSummary();
        s.setUserId(userId);
        s.setMonth(month.toString());
        s.setTotal(expenses.sumAmount(userId, start, end));
        s.setExpenseCount((int) expenses.countInPeriod(userId, start, end));
        s.setIncome(incomes.findByUserId(userId).map(IncomeSetting::getAverageIncome).orElse(BigDecimal.ZERO));
        s.setPreviousTotal(expenses.sumAmount(userId, month.minusMonths(1).atDay(1).atStartOfDay(), start));
        s.setTopCategory(top == null ? null : top.name());
        s.setTopCategoryTotal(top == null ? null : top.total());
        s.setNotWorthItTotal(expenses.sumNotWorthIt(userId, start, end));
        s.setCreatedAt(LocalDateTime.now(clock));
        summaries.saveAndFlush(s);

        events.publish(EventType.MONTH_CLOSED, userId, Map.of("month", month.toString()));
        return true;
    }
}
