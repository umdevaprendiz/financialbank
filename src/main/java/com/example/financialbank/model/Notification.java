package com.example.financialbank.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "notifications",
       uniqueConstraints = @UniqueConstraint(name = "uk_notifications_user_dedupe", columnNames = {"user_id", "dedupe_key"}),
       indexes = @Index(name = "idx_notifications_user_unread", columnList = "user_id, read_at, id"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Só o id: a notificação é criada por consumidores de eventos, sem carregar o usuário.
    // ON DELETE CASCADE no banco (V8).
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 40)
    private String type;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 400)
    private String body;

    // Rota do front para onde o clique leva (ex.: "/gastos").
    @Column(length = 200)
    private String link;

    @Column(name = "dedupe_key", length = 120)
    private String dedupeKey;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;
}
