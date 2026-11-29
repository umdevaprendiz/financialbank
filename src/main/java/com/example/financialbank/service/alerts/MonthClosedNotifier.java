package com.example.financialbank.service.alerts;

import com.example.financialbank.events.DomainEvent;
import com.example.financialbank.events.EventHandler;
import com.example.financialbank.events.EventType;
import com.example.financialbank.model.MonthSummary;
import com.example.financialbank.repository.MonthSummaryRepository;
import com.example.financialbank.service.NotificationService;
import com.example.financialbank.util.Money;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;

// Consumidor de month.closed: avisa a pessoa que o mês fechou, com o resumo em uma frase.
@Component
public class MonthClosedNotifier implements EventHandler {

    private final MonthSummaryRepository summaries;
    private final NotificationService notifications;

    public MonthClosedNotifier(MonthSummaryRepository summaries, NotificationService notifications) {
        this.summaries = summaries;
        this.notifications = notifications;
    }

    @Override
    public String name() {
        return "month-closed-notifier";
    }

    @Override
    public boolean supports(String eventType) {
        return EventType.MONTH_CLOSED.equals(eventType);
    }

    @Override
    public void handle(DomainEvent event) {
        String month = event.payload().get("month").asString();
        MonthSummary s = summaries.findByUserIdAndMonth(event.userId(), month).orElse(null);
        if (s == null) return; // conta excluída: o resumo saiu junto

        YearMonth ym = YearMonth.parse(month);
        StringBuilder body = new StringBuilder()
            .append(Money.brl(s.getTotal())).append(" em ").append(s.getExpenseCount())
            .append(s.getExpenseCount() == 1 ? " gasto" : " gastos");
        if (s.getIncome().signum() > 0) {
            BigDecimal left = s.getIncome().subtract(s.getTotal());
            body.append(left.signum() >= 0 ? ", sobraram " + Money.brl(left) : ", " + Money.brl(left.negate()) + " acima da renda");
        }
        body.append('.');
        if (s.getTopCategory() != null) {
            body.append(" Onde mais saiu dinheiro: ").append(s.getTopCategory()).append('.');
        }
        String title = "Seu mês de " + Money.monthName(ym) + " fechou";
        notifications.notify(event.userId(), NotificationService.MONTH_CLOSED, title, body.toString(),
            "/financas?mes=" + month, "month-closed:" + month);
    }
}
