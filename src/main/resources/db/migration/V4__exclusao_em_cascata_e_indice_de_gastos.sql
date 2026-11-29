-- Excluir um usuário falhava (erro 500) se ele tivesse gastos ou renda cadastrados:
-- as chaves estrangeiras não deixavam apagar a linha de users. Agora o banco apaga junto.
ALTER TABLE expense_entries
    DROP FOREIGN KEY FKp8w9f5273x208dsvhvb3oxjlu,
    ADD CONSTRAINT fk_expense_entries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

ALTER TABLE income_settings
    DROP FOREIGN KEY FKn3w7v7f3duc403l4tw1mfphfe,
    ADD CONSTRAINT fk_income_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;

-- Toda consulta de gastos filtra por usuário e período e ordena por data.
CREATE INDEX idx_expense_entries_user_date ON expense_entries (user_id, date_creation);
