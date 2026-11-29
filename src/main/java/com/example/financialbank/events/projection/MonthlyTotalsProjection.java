package com.example.financialbank.events.projection;

import com.example.financialbank.events.DomainEvent;
import com.example.financialbank.events.EventHandler;
import com.example.financialbank.events.EventType;
import com.example.financialbank.events.ExpenseChanged;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.YearMonth;

// Mantém monthly_category_totals (total por pessoa, mês e categoria) a partir dos eventos
// de gasto. É dela que sai a evolução mensal da página Gastos, sem somar a tabela inteira
// de gastos a cada visita.
//
// Cada evento aplica a diferença: tira o "antes" e soma o "depois". Categoria apagada ou
// gastos movidos (categories.changed) mudam muitos gastos de uma vez: aí recalcula a pessoa
// inteira. Toda madrugada recalcula tudo, por garantia (corrige qualquer desvio, como um
// evento reprocessado fora de ordem depois de uma falha).
@Component
public class MonthlyTotalsProjection implements EventHandler {

    private static final Logger log = LoggerFactory.getLogger(MonthlyTotalsProjection.class);

    private final MonthlyTotalsRepository repository;
    private final JsonMapper json;

    public MonthlyTotalsProjection(MonthlyTotalsRepository repository, JsonMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Override
    public String name() {
        return "monthly-totals";
    }

    @Override
    public boolean supports(String eventType) {
        return EventType.isExpense(eventType) || EventType.CATEGORIES_CHANGED.equals(eventType);
    }

    @Override
    public void handle(DomainEvent event) {
        Long userId = event.userId();
        // Conta excluída depois do evento: os dados dela já saíram em cascata.
        if (userId == null || !repository.userExists(userId)) return;

        if (EventType.CATEGORIES_CHANGED.equals(event.type())) {
            repository.rebuild(userId);
            return;
        }
        ExpenseChanged change = json.treeToValue(event.payload(), ExpenseChanged.class);
        if (change.previousAmount() != null) {
            repository.add(userId, month(change.previousDate()), key(change.previousCategoryId()),
                change.previousAmount().negate(), -1);
        }
        if (change.amount() != null) {
            repository.add(userId, month(change.date()), key(change.categoryId()), change.amount(), 1);
        }
        repository.removeEmpty(userId);
    }

    @Scheduled(cron = "${app.events.projection-rebuild-cron:0 30 3 * * *}", zone = "${app.time-zone}")
    @Transactional
    public void rebuildAll() {
        repository.rebuildAll();
        log.info("Projeção de totais mensais recalculada");
    }

    private static String month(LocalDateTime date) {
        return YearMonth.from(date).toString();
    }

    private static long key(Long categoryId) {
        return categoryId == null ? 0L : categoryId;
    }
}
