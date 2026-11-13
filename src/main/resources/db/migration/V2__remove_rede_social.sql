-- A rede social (feed, curtidas, comentários e perfis públicos) saiu do produto.
-- Em bancos criados antes disso, as tabelas ficaram órfãs: o Hibernate (ddl-auto=update)
-- nunca apaga tabela. Remove na ordem filho -> pai por causa das chaves estrangeiras.
-- Em banco novo nenhuma delas existe e os comandos não fazem nada.

DROP TABLE IF EXISTS comments;
DROP TABLE IF EXISTS post_likes;
DROP TABLE IF EXISTS posts;
DROP TABLE IF EXISTS profiles;
