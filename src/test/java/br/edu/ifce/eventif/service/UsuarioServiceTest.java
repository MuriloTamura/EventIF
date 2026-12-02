package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.CadastroUsuarioDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.security.SessaoUsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SessaoUsuarioService sessaoUsuarioService;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void deveCadastrarParticipanteComSucesso() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("  Maria Silva  ");
        dto.setEmail("  Maria@IFCE.edu.br ");
        dto.setSenha("123456");

        Perfil perfil = new Perfil("ROLE_PARTICIPANTE");

        when(usuarioRepository.existsByEmail("maria@ifce.edu.br")).thenReturn(false);
        when(perfilRepository.findByNome("ROLE_PARTICIPANTE")).thenReturn(Optional.of(perfil));
        when(passwordEncoder.encode("123456")).thenReturn("hash_123456");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario salvo = usuarioService.cadastrarParticipante(dto);

        assertEquals("Maria Silva", salvo.getNome());
        assertEquals("maria@ifce.edu.br", salvo.getEmail());
        assertEquals("hash_123456", salvo.getSenha());
        assertTrue(salvo.isAtivo());
        assertTrue(salvo.getPerfis().contains(perfil));
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void deveLancarExcecaoQuandoEmailJaCadastrado() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Maria Silva");
        dto.setEmail("maria@ifce.edu.br");
        dto.setSenha("123456");

        when(usuarioRepository.existsByEmail("maria@ifce.edu.br")).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> usuarioService.cadastrarParticipante(dto));
    }

    @Test
    void deveAlternarPerfilOrganizador() {
        Perfil participante = new Perfil("ROLE_PARTICIPANTE");
        participante.setId(1L);
        Perfil organizador = new Perfil("ROLE_ORGANIZADOR");
        organizador.setId(2L);

        Usuario usuario = new Usuario("João", "joao@ifce.edu.br", "hash");
        usuario.setId(10L);
        usuario.getPerfis().add(participante);

        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(usuario));
        when(perfilRepository.findByNome("ROLE_ORGANIZADOR")).thenReturn(Optional.of(organizador));

        usuarioService.alternarPerfilOrganizador(10L, "admin@ifce.edu.br");
        assertTrue(usuario.getPerfis().stream().anyMatch(p -> "ROLE_ORGANIZADOR".equals(p.getNome())));

        usuarioService.alternarPerfilOrganizador(10L, "admin@ifce.edu.br");
        assertFalse(usuario.getPerfis().stream().anyMatch(p -> "ROLE_ORGANIZADOR".equals(p.getNome())));
        verify(sessaoUsuarioService, times(2)).expirarSessoesPorEmail("joao@ifce.edu.br");
    }

    @Test
    void deveLancarExcecaoQuandoAdminTentaAlterarProprioPerfil() {
        Usuario admin = new Usuario("Admin", "admin@ifce.edu.br", "hash");
        admin.setId(1L);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(RegraNegocioException.class,
                () -> usuarioService.alternarPerfilOrganizador(1L, "admin@ifce.edu.br"));
    }

    @Test
    void deveNormalizarEmailAoBuscarPorEmail() {
        Usuario usuario = new Usuario("Maria", "maria@ifce.edu.br", "hash");
        when(usuarioRepository.findByEmail("maria@ifce.edu.br")).thenReturn(Optional.of(usuario));

        Usuario encontrado = usuarioService.buscarPorEmail("  MARIA@IFCE.EDU.BR ");

        assertEquals("maria@ifce.edu.br", encontrado.getEmail());
        verify(usuarioRepository).findByEmail("maria@ifce.edu.br");
    }
}
