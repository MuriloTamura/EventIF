package br.edu.ifce.eventif.security;

import br.edu.ifce.eventif.service.UsuarioService;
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
        String emailNormalizado = UsuarioService.normalizarEmail(email);
        if (emailNormalizado.isBlank()) {
            return;
        }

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
            return UsuarioService.normalizarEmail(userDetails.getUsername()).equals(emailNormalizado);
        }
        if (principal instanceof String username) {
            return UsuarioService.normalizarEmail(username).equals(emailNormalizado);
        }
        return false;
    }
}
