-- Cor do personagem do perfil, escolhida no cadastro ou na página Conta.
-- NULL = a pessoa aparece com as iniciais do nome (é o caso das contas que já existiam).
ALTER TABLE users ADD COLUMN avatar VARCHAR(16) NULL;
