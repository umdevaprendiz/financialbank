-- LGPD: quando a pessoa aceitou os Termos de Uso e a Política de Privacidade (no cadastro).
-- Contas criadas antes desta versão ficam com NULL.
ALTER TABLE users ADD COLUMN termos_aceitos_em DATETIME(6) NULL;
