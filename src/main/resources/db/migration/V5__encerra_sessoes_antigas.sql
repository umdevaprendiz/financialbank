-- As sessões guardam objetos Java serializados (usuário logado, token do Spring Security).
-- Com a troca de versão do Spring e a mudança na classe User, as sessões abertas antes
-- desta versão não seriam mais lidas e cada requisição delas daria erro. Encerrar todas:
-- quem estava logado só precisa entrar de novo. As linhas de SPRING_SESSION_ATTRIBUTES
-- saem junto (ON DELETE CASCADE).
DELETE FROM SPRING_SESSION;
