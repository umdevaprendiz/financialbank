package com.example.financialbank.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "month_summaries",
       uniqueConstraints = @UniqueConstraint(name = "uk_month_summaries_user_month", columnNames = {"user_id", "month"}))
public class MonthSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ON DELETE CASCADE no banco (V11).
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 7, columnDefinition = "char(7)")
    private String month;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Column(name = "expense_count", nullable = false)
    private int expenseCount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal income;

    @Column(name = "previous_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal previousTotal;

    @Column(name = "top_category", length = 40)
    private String topCategory;

    @Column(name = "top_category_total", precision = 14, scale = 2)
    private BigDecimal topCategoryTotal;

    @Column(name = "not_worth_it_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal notWorthItTotal;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
