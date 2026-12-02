package br.edu.ifce.eventif.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SessaoUsuarioService {

    private final SessionRegistry sessionRegistry;

    public SessaoUsuarioService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public void expirarSessoesPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String emailNormalizado = email.trim().toLowerCase();

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (correspondeAoEmail(principal, emailNormalizado)) {
                List<SessionInformation> sessoes = sessionRegistry.getAllSessions(principal, false);
                for (SessionInformation sessao : sessoes) {
                    sessao.expireNow();
                }
            }
        }
    }

    private boolean correspondeAoEmail(Object principal, String emailNormalizado) {
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername() != null
                    && userDetails.getUsername().trim().toLowerCase().equals(emailNormalizado);
        }
        if (principal instanceof String username) {
            return username.trim().toLowerCase().equals(emailNormalizado);
        }
        return false;
    }
}
