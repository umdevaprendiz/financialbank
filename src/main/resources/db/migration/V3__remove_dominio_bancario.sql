-- O app organiza gastos, não movimenta dinheiro: contas bancárias e transações saíram do
-- código (nenhuma rota criava esses registros). transactions primeiro, porque aponta para accounts.
DROP TABLE IF EXISTS transactions;
DROP TABLE IF EXISTS accounts;
