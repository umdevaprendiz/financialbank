-- Orçamento mensal por categoria: "Lazer: até R$ 400 por mês". Vale para todos os meses
-- até a pessoa mudar. Apagar a categoria apaga o orçamento dela.
CREATE TABLE budgets (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    user_id       BIGINT        NOT NULL,
    category_id   BIGINT        NOT NULL,
    monthly_limit DECIMAL(14,2) NOT NULL,
    updated_at    DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_budgets_user_category UNIQUE (user_id, category_id),
    CONSTRAINT fk_budgets_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_budgets_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
