package com.example.financialbank.service;

import com.example.financialbank.dto.response.ExpenseView;
import com.example.financialbank.dto.response.MonthTotalView;
import com.example.financialbank.dto.response.SpendingView;
import com.example.financialbank.events.projection.MonthlyTotalsRepository;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.ExpenseEntryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Visão de "quanto e com o que gastei" num período escolhido. O resumo do mês (com renda)
// fica no ExpenseService; aqui é só o lado dos gastos, para qualquer intervalo.
@Service
@Transactional(readOnly = true)
public class SpendingService {

    // Um ano cobre "este ano até agora" e ainda deixa o gráfico diário legível no front.
    static final int MAX_DAYS = 366;
    static final int MAX_MONTHS = 24;
    private static final int TOP_EXPENSES = 5;

    private final ExpenseEntryRepository expenseRepository;
    private final MonthlyTotalsRepository monthlyTotals;
    private final Clock clock;

    public SpendingService(ExpenseEntryRepository expenseRepository, MonthlyTotalsRepository monthlyTotals, Clock clock) {
        this.expenseRepository = expenseRepository;
        this.monthlyTotals = monthlyTotals;
        this.clock = clock;
    }

    public SpendingView getSpending(User user, LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new BusinessException("Informe o início e o fim do período.");
        if (to.isBefore(from)) throw new BusinessException("O fim do período vem antes do início.");
        int days = (int) ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) throw new BusinessException("Período longo demais (máximo de " + MAX_DAYS + " dias).");

        Long userId = user.getId();
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        LocalDate previousTo = from.minusDays(1);
        LocalDate previousFrom = previousTo.minusDays(days - 1L);

        BigDecimal total = expenseRepository.sumAmount(userId, start, end);
        BigDecimal previousTotal = expenseRepository.sumAmount(userId, previousFrom.atStartOfDay(), start);

        // A média é pelos dias que já passaram: num período que inclui o futuro (esta semana,
        // este mês), dividir pelos dias inteiros puxaria a média para baixo sem motivo.
        LocalDate today = LocalDate.now(clock);
        LocalDate lastCounted = to.isAfter(today) ? today : to;
        int elapsed = lastCounted.isBefore(from) ? 0 : (int) ChronoUnit.DAYS.between(from, lastCounted) + 1;
        BigDecimal dailyAverage = elapsed == 0 ? BigDecimal.ZERO
            : total.divide(BigDecimal.valueOf(elapsed), 2, RoundingMode.HALF_UP);

        List<ExpenseView> top = expenseRepository
            .findTopInPeriod(userId, start, end, PageRequest.of(0, TOP_EXPENSES))
            .stream().map(ExpenseView::of).toList();

        return new SpendingView(
            from, to, days,
            total,
            expenseRepository.countInPeriod(userId, start, end),
            dailyAverage,
            previousFrom, previousTo,
            previousTotal,
            ExpenseService.percentOf(total.subtract(previousTotal), previousTotal),
            expenseRepository.sumByCategory(userId, start, end),
            expenseRepository.sumByPaymentMethod(userId, start, end),
            top,
            ExpenseService.fillDays(from, days, expenseRepository.sumByDay(userId, start, end)));
    }

    // Os últimos N meses até "until" (inclusive), em ordem, com zero nos meses sem gasto.
    public List<MonthTotalView> getEvolution(User user, YearMonth until, int months) {
        if (months < 1 || months > MAX_MONTHS) {
            throw new BusinessException("Escolha entre 1 e " + MAX_MONTHS + " meses.");
        }
        YearMonth first = until.minusMonths(months - 1L);

        // Lê da projeção mantida pelos eventos (MonthlyTotalsProjection), não dos gastos.
        Map<YearMonth, MonthTotalView> byMonth = new HashMap<>();
        for (MonthlyTotalsRepository.MonthRow row : monthlyTotals.sumByMonth(user.getId(), first.toString(), until.toString())) {
            byMonth.put(YearMonth.parse(row.month()), new MonthTotalView(row.month(), row.total(), row.count()));
        }
        List<MonthTotalView> result = new ArrayList<>(months);
        for (YearMonth ym = first; !ym.isAfter(until); ym = ym.plusMonths(1)) {
            result.add(byMonth.getOrDefault(ym, new MonthTotalView(ym.toString(), BigDecimal.ZERO, 0)));
        }
        return result;
    }
}
