-- A confirmação de e-mail saiu do app (não há provedor de e-mail): a coluna que guardava
-- se o e-mail estava confirmado (PENDING/VERIFIED) ficou sem uso.
ALTER TABLE users DROP COLUMN situation_email;
