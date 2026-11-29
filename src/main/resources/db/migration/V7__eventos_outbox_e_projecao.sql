-- Eventos de domínio (gasto lançado, editado, apagado; renda alterada; cadastro...).
--
-- Outbox: o evento é gravado na MESMA transação da mudança que ele descreve. Assim nunca
-- existe gasto salvo sem evento, nem evento de gasto que não foi salvo. Um relay lê as
-- linhas pendentes e entrega ao transporte (Kafka, ou dentro da própria API sem Kafka).
CREATE TABLE outbox_events (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    event_id        CHAR(36)      NOT NULL,
    event_type      VARCHAR(60)   NOT NULL,
    user_id         BIGINT        NULL,
    envelope        VARCHAR(4000) NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    published_at    DATETIME(6)   NULL,
    attempts        INT           NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6)   NULL,
    last_error      VARCHAR(500)  NULL,
    -- Desistiu depois de muitas tentativas (a "fila de mortos" do transporte local).
    -- Para reenviar: UPDATE outbox_events SET failed_at = NULL, attempts = 0 WHERE id = ...
    failed_at       DATETIME(6)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_outbox_events_event_id UNIQUE (event_id),
    INDEX idx_outbox_events_pending (published_at, failed_at, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Idempotência: cada consumidor anota os eventos que já processou. Um evento entregue
-- duas vezes (retry, rebalance do Kafka, relay repetindo) é ignorado na segunda.
CREATE TABLE processed_events (
    event_id     CHAR(36)    NOT NULL,
    consumer     VARCHAR(60) NOT NULL,
    processed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (event_id, consumer)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Projeção (read model): total e quantidade de gastos por pessoa, mês e categoria,
-- mantida pelos eventos. category_key = 0 quando o gasto não tem categoria (uma chave
-- primária não aceita NULL).
CREATE TABLE monthly_category_totals (
    user_id      BIGINT        NOT NULL,
    month        CHAR(7)       NOT NULL,
    category_key BIGINT        NOT NULL,
    total        DECIMAL(14,2) NOT NULL,
    count        INT           NOT NULL,
    PRIMARY KEY (user_id, month, category_key),
    CONSTRAINT fk_monthly_category_totals_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Gastos que já existiam entram na projeção agora; daqui em diante, só por eventos.
INSERT INTO monthly_category_totals (user_id, month, category_key, total, count)
SELECT user_id, DATE_FORMAT(date_creation, '%Y-%m'), COALESCE(category_id, 0), SUM(amount), COUNT(*)
FROM expense_entries
WHERE date_creation IS NOT NULL
GROUP BY user_id, DATE_FORMAT(date_creation, '%Y-%m'), COALESCE(category_id, 0);
