package br.edu.ifce.eventif.security;

import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void deveNormalizarEmailNoLoginECarregarAuthorities() {
        Usuario usuario = new Usuario("Admin", "admin@eventif.edu.br", "hash");
        usuario.setAtivo(true);
        usuario.getPerfis().add(new Perfil("ROLE_ADMIN"));

        when(usuarioRepository.findByEmail("admin@eventif.edu.br")).thenReturn(Optional.of(usuario));

        UserDetails details = customUserDetailsService.loadUserByUsername("  ADMIN@EventIF.edu.br  ");

        assertEquals("admin@eventif.edu.br", details.getUsername());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
        verify(usuarioRepository).findByEmail("admin@eventif.edu.br");
    }

    @Test
    void deveLancarExcecaoQuandoEmailNaoEncontrado() {
        when(usuarioRepository.findByEmail("inexistente@eventif.edu.br")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername("  INEXISTENTE@EventIF.edu.br "));
    }
}
