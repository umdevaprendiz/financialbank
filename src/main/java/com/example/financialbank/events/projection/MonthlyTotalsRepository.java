package com.example.financialbank.events.projection;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

// SQL da projeção monthly_category_totals (V7). Direto em JDBC: são upserts e
// recomposições em lote, que no JPA virariam leitura + escrita linha a linha.
@Repository
public class MonthlyTotalsRepository {

    public record MonthRow(String month, BigDecimal total, long count) {}

    private static final String REBUILD_SELECT = """
        select user_id, date_format(date_creation, '%Y-%m'), coalesce(category_id, 0), sum(amount), count(*)
        from expense_entries
        where date_creation is not null
        """;
    private static final String REBUILD_GROUP = " group by user_id, date_format(date_creation, '%Y-%m'), coalesce(category_id, 0)";

    private final JdbcTemplate jdbc;

    public MonthlyTotalsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Soma (ou subtrai) num mês/categoria, criando a linha se não existir.
    public void add(Long userId, String month, long categoryKey, BigDecimal amount, int count) {
        jdbc.update("""
            insert into monthly_category_totals (user_id, month, category_key, total, count)
            values (?, ?, ?, ?, ?) as novo
            on duplicate key update total = monthly_category_totals.total + novo.total,
                                    count = monthly_category_totals.count + novo.count
            """, userId, month, categoryKey, amount, count);
    }

    // Linha que zerou (o último gasto do mês naquela categoria saiu) não precisa existir.
    public void removeEmpty(Long userId) {
        jdbc.update("delete from monthly_category_totals where user_id = ? and count <= 0", userId);
    }

    // Recalcula a projeção de uma pessoa a partir dos gastos (fonte da verdade).
    public void rebuild(Long userId) {
        jdbc.update("delete from monthly_category_totals where user_id = ?", userId);
        jdbc.update("insert into monthly_category_totals (user_id, month, category_key, total, count) "
            + REBUILD_SELECT + " and user_id = ?" + REBUILD_GROUP, userId);
    }

    public void rebuildAll() {
        jdbc.update("delete from monthly_category_totals");
        jdbc.update("insert into monthly_category_totals (user_id, month, category_key, total, count) "
            + REBUILD_SELECT + REBUILD_GROUP);
    }

    public boolean userExists(Long userId) {
        Integer n = jdbc.queryForObject("select count(*) from users where id = ?", Integer.class, userId);
        return n != null && n > 0;
    }

    // Meses com gasto entre "from" e "to" (inclusive, formato 2026-11).
    public List<MonthRow> sumByMonth(Long userId, String from, String to) {
        return jdbc.query("""
            select month, sum(total), sum(count)
            from monthly_category_totals
            where user_id = ? and month between ? and ?
            group by month
            order by month
            """, (rs, i) -> new MonthRow(rs.getString(1), rs.getBigDecimal(2), rs.getLong(3)), userId, from, to);
    }
}
