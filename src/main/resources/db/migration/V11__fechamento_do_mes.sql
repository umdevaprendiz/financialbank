-- Resumo de cada mês que terminou, gerado na virada do mês. Fica guardado como estava no
-- fechamento: editar um gasto antigo depois não reescreve o resumo (o resumo do mês, na
-- tela de Finanças, continua sempre calculado na hora).
CREATE TABLE month_summaries (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    user_id            BIGINT        NOT NULL,
    month              CHAR(7)       NOT NULL,
    total              DECIMAL(14,2) NOT NULL,
    expense_count      INT           NOT NULL,
    income             DECIMAL(14,2) NOT NULL,
    previous_total     DECIMAL(14,2) NOT NULL,
    top_category       VARCHAR(40)   NULL,
    top_category_total DECIMAL(14,2) NULL,
    not_worth_it_total DECIMAL(14,2) NOT NULL,
    created_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_month_summaries_user_month UNIQUE (user_id, month),
    CONSTRAINT fk_month_summaries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
