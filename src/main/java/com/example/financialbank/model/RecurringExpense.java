package com.example.financialbank.model;

import com.example.financialbank.enums.PaymentMethod;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Getter
@Setter
@Entity
@Table(name = "recurring_expenses",
       indexes = @Index(name = "idx_recurring_expenses_active", columnList = "active, day_of_month"))
public class RecurringExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ON DELETE CASCADE no banco (V10).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    // ON DELETE SET NULL no banco (V10).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Category category;

    // 1 a 31. Em mês mais curto, vale o último dia (dia 31 em fevereiro = dia 28/29).
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "day_of_month", nullable = false)
    private int dayOfMonth;

    // 0 = sem lembrete.
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "remind_days_before", nullable = false)
    private int remindDaysBefore;

    @Column(nullable = false)
    private boolean active = true;

    // Último mês em que o gasto foi lançado ("2026-11").
    @Column(name = "last_posted_month", length = 7, columnDefinition = "char(7)")
    private String lastPostedMonth;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public LocalDate dueDateIn(YearMonth month) {
        return month.atDay(Math.min(dayOfMonth, month.lengthOfMonth()));
    }

    public boolean postedIn(YearMonth month) {
        return month.toString().equals(lastPostedMonth);
    }
}
