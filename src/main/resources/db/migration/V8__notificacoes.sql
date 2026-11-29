-- Central de notificações (alertas de gasto, orçamento, lembretes, fechamento do mês).
-- dedupe_key evita repetir o mesmo aviso: "passou de 80% da renda em 2026-11" é criado
-- uma vez só, por mais gastos que entrem depois (e por mais que o evento seja reentregue).
CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(40)  NOT NULL,
    title      VARCHAR(120) NOT NULL,
    body       VARCHAR(400) NOT NULL,
    link       VARCHAR(200) NULL,
    dedupe_key VARCHAR(120) NULL,
    created_at DATETIME(6)  NOT NULL,
    read_at    DATETIME(6)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_notifications_user_dedupe UNIQUE (user_id, dedupe_key),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notifications_user_unread (user_id, read_at, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
