package com.example.financialbank.model;

import com.example.financialbank.enums.PaymentMethod;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// @Getter/@Setter em vez de @Data: o equals/hashCode/toString do @Data numa entidade
// percorreria o relacionamento com User (consulta extra, ou erro fora de transação).
@Getter
@Setter
@Entity
@Table(name = "expense_entries",
       indexes = @Index(name = "idx_expense_entries_user_date", columnList = "user_id, date_creation"))
public class ExpenseEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: listar gastos não precisa carregar o usuário de novo a cada consulta.
    // ON DELETE CASCADE no banco (V4): excluir o usuário apaga os gastos dele.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    @Column(length = 200)
    private String description;

    private Boolean worthIt;

    @Column(length = 300)
    private String reason;

    // Opcional. ON DELETE SET NULL no banco (V6): apagar a categoria deixa o gasto sem categoria.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private Category category;

    // Quando o gasto aconteceu (o nome da coluna é de quando só existia "lançar agora").
    // Preenchido pelo ExpenseService com o relógio da aplicação (fuso de app.time-zone),
    // e não pelo fuso do servidor, que num container costuma ser UTC. A pessoa pode
    // escolher outro dia ao lançar ou editar (gasto de ontem esquecido).
    @Column(name = "date_creation")
    private LocalDateTime dateCreation;
}
