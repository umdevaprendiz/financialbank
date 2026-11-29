package com.example.financialbank.service.alerts;

import com.example.financialbank.events.DomainEvent;
import com.example.financialbank.events.EventHandler;
import com.example.financialbank.events.EventType;
import com.example.financialbank.events.ExpenseChanged;
import com.example.financialbank.model.IncomeSetting;
import com.example.financialbank.repository.ExpenseEntryRepository;
import com.example.financialbank.repository.IncomeSettingRepository;
import com.example.financialbank.repository.UserRepository;
import com.example.financialbank.service.NotificationService;
import com.example.financialbank.util.Money;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

// Consumidor de eventos que avisa quando os gastos do mês atual passam de 80% e de 100%
// da renda (o alerta prometido na página inicial). Os alertas de orçamento por categoria
// ficam no BudgetAlerts, chamado daqui para o mesmo evento.
//
// Olha o total de verdade no banco (não a projeção): o aviso precisa considerar o gasto
// que acabou de entrar, e a projeção é outro consumidor, que pode estar um passo atrás.
@Component
public class SpendingAlertsHandler implements EventHandler {

    static final BigDecimal WARNING = new BigDecimal("80");
    static final BigDecimal LIMIT = new BigDecimal("100");

    private final ExpenseEntryRepository expenses;
    private final IncomeSettingRepository incomes;
    private final UserRepository users;
    private final NotificationService notifications;
    private final BudgetAlerts budgetAlerts;
    private final JsonMapper json;
    private final Clock clock;

    public SpendingAlertsHandler(ExpenseEntryRepository expenses, IncomeSettingRepository incomes, UserRepository users,
                                 NotificationService notifications, BudgetAlerts budgetAlerts, JsonMapper json, Clock clock) {
        this.expenses = expenses;
        this.incomes = incomes;
        this.users = users;
        this.notifications = notifications;
        this.budgetAlerts = budgetAlerts;
        this.json = json;
        this.clock = clock;
    }

    @Override
    public String name() {
        return "spending-alerts";
    }

    @Override
    public boolean supports(String eventType) {
        return EventType.EXPENSE_CREATED.equals(eventType) || EventType.EXPENSE_UPDATED.equals(eventType)
            || EventType.INCOME_CHANGED.equals(eventType) || EventType.BUDGET_CHANGED.equals(eventType);
    }

    @Override
    public void handle(DomainEvent event) {
        Long userId = event.userId();
        if (userId == null || !users.existsById(userId)) return;
        YearMonth current = YearMonth.now(clock);

        if (EventType.INCOME_CHANGED.equals(event.type())) {
            checkIncome(userId, current);
            return;
        }
        if (EventType.BUDGET_CHANGED.equals(event.type())) {
            budgetAlerts.check(userId, event.payload().get("categoryId").asLong(), current);
            return;
        }
        ExpenseChanged change = json.treeToValue(event.payload(), ExpenseChanged.class);
        // Só o mês atual interessa: lançar um gasto antigo não é motivo para alarme hoje.
        if (change.date() == null || !YearMonth.from(change.date()).equals(current)) return;
        checkIncome(userId, current);
        if (change.categoryId() != null) {
            budgetAlerts.check(userId, change.categoryId(), current);
        }
    }

    void checkIncome(Long userId, YearMonth month) {
        BigDecimal income = incomes.findByUserId(userId).map(IncomeSetting::getAverageIncome).orElse(BigDecimal.ZERO);
        if (income.signum() <= 0) return;
        BigDecimal spent = expenses.sumAmount(userId, month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
        BigDecimal percent = Money.percent(spent, income);
        String monthName = Money.monthName(month);

        if (percent.compareTo(LIMIT) >= 0) {
            notifications.notify(userId, NotificationService.INCOME_ALERT,
                "Os gastos de " + monthName + " passaram da renda",
                "Você gastou " + Money.brl(spent) + " de " + Money.brl(income) + " (" + Money.whole(percent) + "%). "
                    + "Vale olhar onde dá para segurar até o mês virar.",
                "/gastos", "income-100:" + month);
        } else if (percent.compareTo(WARNING) >= 0) {
            int daysLeft = month.lengthOfMonth() - LocalDate.now(clock).getDayOfMonth() + 1;
            notifications.notify(userId, NotificationService.INCOME_ALERT,
                "Você já usou " + Money.whole(percent) + "% da renda de " + monthName,
                "Restam " + Money.brl(income.subtract(spent)) + " para os próximos " + daysLeft + " dias.",
                "/financas", "income-80:" + month);
        }
    }
}
