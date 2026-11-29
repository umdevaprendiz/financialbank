-- Gastos que se repetem todo mês (aluguel, assinaturas, mensalidades). No dia do
-- vencimento o app lança o gasto sozinho; alguns dias antes, manda um lembrete.
-- last_posted_month impede lançar duas vezes no mesmo mês (também com a API reiniciando
-- ou com mais de uma instância rodando o agendador).
CREATE TABLE recurring_expenses (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    user_id            BIGINT        NOT NULL,
    description        VARCHAR(200)  NOT NULL,
    amount             DECIMAL(14,2) NOT NULL,
    payment_method     VARCHAR(20)   NOT NULL,
    category_id        BIGINT        NULL,
    day_of_month       TINYINT       NOT NULL,
    remind_days_before TINYINT       NOT NULL,
    active             BIT(1)        NOT NULL,
    last_posted_month  CHAR(7)       NULL,
    created_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_recurring_expenses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_recurring_expenses_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE SET NULL,
    INDEX idx_recurring_expenses_active (active, day_of_month)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
