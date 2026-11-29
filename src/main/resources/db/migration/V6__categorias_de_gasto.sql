-- Categorias de gasto. Cada pessoa tem as suas: as padrão são copiadas no cadastro
-- (DefaultCategories, no código) e daí em diante podem ser renomeadas ou apagadas.
-- O nome é único por pessoa sem diferenciar maiúscula nem acento (collation padrão
-- utf8mb4_0900_ai_ci): "Saude" e "saúde" contam como a mesma categoria.
CREATE TABLE categories (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    name       VARCHAR(40) NOT NULL,
    color      VARCHAR(7)  NOT NULL,
    icon       VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_user_name UNIQUE (user_id, name),
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Apagar uma categoria não apaga os gastos: eles ficam "sem categoria".
ALTER TABLE expense_entries
    ADD COLUMN category_id BIGINT NULL,
    ADD CONSTRAINT fk_expense_entries_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE SET NULL;

-- Quem já tinha conta ganha as mesmas categorias padrão de quem se cadastra agora.
-- Manter igual à lista de DefaultCategories.
INSERT INTO categories (user_id, name, color, icon, created_at)
SELECT u.id, d.name, d.color, d.icon, NOW(6)
FROM users u
CROSS JOIN (
    SELECT 1 AS pos, 'Alimentação' AS name, '#338CED' AS color, 'FOOD' AS icon
    UNION ALL SELECT 2, 'Transporte',  '#E76624', 'TRANSPORT'
    UNION ALL SELECT 3, 'Moradia',     '#00A888', 'HOME'
    UNION ALL SELECT 4, 'Lazer',       '#D28E05', 'FUN'
    UNION ALL SELECT 5, 'Saúde',       '#E24D8B', 'HEALTH'
    UNION ALL SELECT 6, 'Assinaturas', '#0AAC23', 'SUBSCRIPTION'
    UNION ALL SELECT 7, 'Educação',    '#9887EF', 'EDUCATION'
    UNION ALL SELECT 8, 'Outros',      '#8A90A0', 'OTHER'
) d
ORDER BY u.id, d.pos;
