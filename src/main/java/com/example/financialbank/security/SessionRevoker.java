package com.example.financialbank.security;

import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;

// Derruba sessões abertas de um usuário (as sessões ficam no banco via Spring Session JDBC).
// Usado quando a senha muda, quando o admin bloqueia ou exclui alguém: sem isso, quem já
// estava logado continuava com acesso até a sessão expirar.
@Service
public class SessionRevoker {

    private final FindByIndexNameSessionRepository<? extends Session> sessions;

    public SessionRevoker(FindByIndexNameSessionRepository<? extends Session> sessions) {
        this.sessions = sessions;
    }

    public void revokeAll(String email) {
        revokeAllExcept(email, null);
    }

    public void revokeAllExcept(String email, String keepSessionId) {
        sessions.findByPrincipalName(email).keySet().stream()
            .filter(id -> !id.equals(keepSessionId))
            .forEach(sessions::deleteById);
    }
}
