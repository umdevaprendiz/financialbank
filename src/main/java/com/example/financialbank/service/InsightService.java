package com.example.financialbank.service;

import com.example.financialbank.dto.response.InsightView;
import com.example.financialbank.dto.response.SpendingByCategoryView;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.util.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Observações automáticas sobre o mês, comparando com o mês anterior: onde mais saiu
// dinheiro, o que cresceu ou caiu, termos que apareceram mais ("+32% com delivery"),
// o que não valeu a pena e o ritmo de gasto. Regras simples e explicáveis, sem IA.
@Service
@Transactional(readOnly = true)
public class InsightService {

    // Mudanças pequenas ou em valores baixos não viram observação: seriam ruído.
    static final BigDecimal MIN_CHANGE_PERCENT = new BigDecimal("20");
    static final BigDecimal MIN_AMOUNT = new BigDecimal("50");
    static final BigDecimal MIN_TERM_AMOUNT = new BigDecimal("30");
    private static final int MAX_INSIGHTS = 6;
    // Primeiras palavras que não dizem nada sobre o gasto.
    private static final Set<String> STOPWORDS = Set.of(
        "de", "do", "da", "dos", "das", "no", "na", "nos", "nas", "com", "para", "pra", "pro", "e", "o", "a",
        "os", "as", "um", "uma", "em", "por", "meu", "minha", "conta", "pagamento", "compra", "gasto");

    private final ExpenseEntryRepository expenses;
    private final IncomeService incomeService;
    private final Clock clock;

    public InsightService(ExpenseEntryRepository expenses, IncomeService incomeService, Clock clock) {
        this.expenses = expenses;
        this.incomeService = incomeService;
        this.clock = clock;
    }

    public List<InsightView> insights(User user, YearMonth month) {
        Long userId = user.getId();
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime previousStart = month.minusMonths(1).atDay(1).atStartOfDay();
        String previousName = Money.monthName(month.minusMonths(1));

        List<SpendingByCategoryView> current = expenses.sumByCategory(userId, start, end);
        List<SpendingByCategoryView> previous = expenses.sumByCategory(userId, previousStart, start);
        BigDecimal total = current.stream().map(SpendingByCategoryView::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) return List.of();

        List<InsightView> result = new ArrayList<>();
        pace(userId, month, total).ifPresent(result::add);

        // Onde mais saiu dinheiro.
        current.stream().filter(c -> c.categoryId() != null).findFirst().ifPresent(top -> result.add(new InsightView(
            "TOP_CATEGORY", "NEUTRAL",
            top.name() + " foi onde mais saiu dinheiro",
            Money.brl(top.total()) + " em " + top.count() + (top.count() == 1 ? " gasto" : " gastos")
                + ", " + Money.rounded(Money.percent(top.total(), total)) + "% do mês.")));

        // Categorias que cresceram ou caíram em relação ao mês anterior.
        Map<Long, BigDecimal> before = new HashMap<>();
        previous.stream().filter(p -> p.categoryId() != null).forEach(p -> before.put(p.categoryId(), p.total()));
        record Change(SpendingByCategoryView now, BigDecimal before, BigDecimal diff, BigDecimal percent) {}
        List<Change> changes = current.stream()
            .filter(c -> c.categoryId() != null && before.containsKey(c.categoryId()))
            .map(c -> {
                BigDecimal b = before.get(c.categoryId());
                return new Change(c, b, c.total().subtract(b), Money.percent(c.total().subtract(b), b));
            })
            .filter(ch -> ch.percent().abs().compareTo(MIN_CHANGE_PERCENT) >= 0
                && ch.now().total().max(ch.before()).compareTo(MIN_AMOUNT) >= 0)
            .sorted(Comparator.comparing((Change ch) -> ch.diff().abs()).reversed())
            .toList();
        changes.stream().filter(ch -> ch.diff().signum() > 0).limit(2).forEach(ch -> result.add(new InsightView(
            "CATEGORY_UP", "NEGATIVE",
            "+" + Money.whole(ch.percent()) + "% com " + ch.now().name(),
            Money.brl(ch.now().total()) + " contra " + Money.brl(ch.before()) + " em " + previousName + ".")));
        changes.stream().filter(ch -> ch.diff().signum() < 0).limit(1).forEach(ch -> result.add(new InsightView(
            "CATEGORY_DOWN", "POSITIVE",
            "−" + Money.whole(ch.percent().abs()) + "% com " + ch.now().name(),
            "Você gastou " + Money.brl(ch.diff().abs()) + " a menos que em " + previousName + ".")));

        termGrowth(userId, start, end, previousStart, previousName).ifPresent(result::add);
        notWorthIt(userId, start, end).ifPresent(result::add);
        return result.size() > MAX_INSIGHTS ? result.subList(0, MAX_INSIGHTS) : result;
    }

    // Mês atual: no ritmo de hoje, fecha acima ou abaixo da renda?
    private Optional<InsightView> pace(Long userId, YearMonth month, BigDecimal total) {
        LocalDate today = LocalDate.now(clock);
        if (!month.equals(YearMonth.from(today))) return Optional.empty();
        BigDecimal income = incomeService.getIncome(userWithId(userId));
        if (income.signum() <= 0) return Optional.empty();
        BigDecimal projected = total.multiply(BigDecimal.valueOf(month.lengthOfMonth()))
            .divide(BigDecimal.valueOf(today.getDayOfMonth()), 2, RoundingMode.HALF_UP);
        if (projected.compareTo(income) > 0) {
            return Optional.of(new InsightView("PACE", "NEGATIVE",
                "No ritmo de hoje, o mês fecha acima da renda",
                "Projeção de " + Money.brl(projected) + ", " + Money.brl(projected.subtract(income)) + " a mais que a renda."));
        }
        return Optional.of(new InsightView("PACE", "POSITIVE",
            "No ritmo de hoje, sobram " + Money.brl(income.subtract(projected)),
            "O mês deve fechar em torno de " + Money.brl(projected) + "."));
    }

    // Primeira palavra da descrição que mais cresceu ("delivery", "uber", "ifood").
    private Optional<InsightView> termGrowth(Long userId, LocalDateTime start, LocalDateTime end,
                                                       LocalDateTime previousStart, String previousName) {
        Map<String, BigDecimal[]> now = termTotals(expenses.descriptionsInPeriod(userId, start, end));
        Map<String, BigDecimal[]> before = termTotals(expenses.descriptionsInPeriod(userId, previousStart, start));
        String best = null;
        BigDecimal bestPercent = BigDecimal.ZERO;
        for (var entry : now.entrySet()) {
            BigDecimal[] b = before.get(entry.getKey());
            BigDecimal[] n = entry.getValue();
            if (b == null || b[0].compareTo(MIN_TERM_AMOUNT) < 0 || n[1].intValue() < 2) continue;
            BigDecimal percent = Money.percent(n[0].subtract(b[0]), b[0]);
            if (percent.compareTo(new BigDecimal("25")) >= 0 && percent.compareTo(bestPercent) > 0) {
                best = entry.getKey();
                bestPercent = percent;
            }
        }
        if (best == null) return Optional.empty();
        BigDecimal[] n = now.get(best);
        return Optional.of(new InsightView("TERM_UP", "NEGATIVE",
            "+" + Money.whole(bestPercent) + "% com " + best,
            Money.brl(n[0]) + " em " + n[1].intValue() + " gastos com \"" + best + "\", contra "
                + Money.brl(before.get(best)[0]) + " em " + previousName + "."));
    }

    // termo -> [soma, quantidade]
    private static Map<String, BigDecimal[]> termTotals(List<Object[]> rows) {
        Map<String, BigDecimal[]> totals = new HashMap<>();
        for (Object[] row : rows) {
            String[] words = CategoryService.normalize((String) row[0]).split(" ");
            String term = null;
            for (String w : words) {
                if (w.length() >= 3 && !STOPWORDS.contains(w)) {
                    term = w;
                    break;
                }
            }
            if (term == null) continue;
            BigDecimal[] t = totals.computeIfAbsent(term, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            t[0] = t[0].add((BigDecimal) row[1]);
            t[1] = t[1].add(BigDecimal.ONE);
        }
        return totals;
    }

    private Optional<InsightView> notWorthIt(Long userId, LocalDateTime start, LocalDateTime end) {
        List<SpendingByCategoryView> rows = expenses.sumNotWorthItByCategory(userId, start, end);
        BigDecimal total = rows.stream().map(SpendingByCategoryView::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) return Optional.empty();
        SpendingByCategoryView top = rows.getFirst();
        String where = top.name() == null ? "" : ", a maior parte em " + top.name() + " (" + Money.brl(top.total()) + ")";
        long count = rows.stream().mapToLong(SpendingByCategoryView::count).sum();
        return Optional.of(new InsightView("NOT_WORTH_IT", "NEGATIVE",
            Money.brl(total) + " não valeram a pena",
            count + (count == 1 ? " gasto marcado" : " gastos marcados") + " como \"não valeu\"" + where + "."));
    }

    private static User userWithId(Long id) {
        User u = new User();
        u.setId(id);
        return u;
    }
}
