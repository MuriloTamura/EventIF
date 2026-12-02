package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.CadastroUsuarioDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Perfil;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.repository.PerfilRepository;
import br.edu.ifce.eventif.repository.UsuarioRepository;
import br.edu.ifce.eventif.security.SessaoUsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private static final String ROLE_PARTICIPANTE = "ROLE_PARTICIPANTE";
    private static final String ROLE_ORGANIZADOR = "ROLE_ORGANIZADOR";

    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessaoUsuarioService sessaoUsuarioService;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PerfilRepository perfilRepository,
                          PasswordEncoder passwordEncoder,
                          SessaoUsuarioService sessaoUsuarioService) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessaoUsuarioService = sessaoUsuarioService;
    }

    @Transactional
    public Usuario cadastrarParticipante(CadastroUsuarioDTO dto) {
        String emailNormalizado = dto.getEmail().trim().toLowerCase();
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("Já existe uma conta cadastrada com este e-mail.");
        }

        Perfil perfilParticipante = perfilRepository.findByNome(ROLE_PARTICIPANTE)
                .orElseThrow(() -> new RegraNegocioException("Perfil padrão de participante não encontrado."));

        Usuario usuario = new Usuario(
                dto.getNome().trim(),
                emailNormalizado,
                passwordEncoder.encode(dto.getSenha())
        );
        usuario.setAtivo(true);
        usuario.getPerfis().add(perfilParticipante);

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByNomeAsc();
    }

    @Transactional
    public void alternarPerfilOrganizador(Long usuarioId, String emailAdminLogado) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));

        if (emailAdminLogado != null
                && usuario.getEmail().equalsIgnoreCase(emailAdminLogado.trim())) {
            throw new RegraNegocioException("Você não pode alterar o seu próprio perfil.");
        }

        Perfil perfilOrganizador = perfilRepository.findByNome(ROLE_ORGANIZADOR)
                .orElseThrow(() -> new RegraNegocioException("Perfil de organizador não encontrado."));

        boolean possuiOrganizador = usuario.getPerfis().stream()
                .anyMatch(perfil -> ROLE_ORGANIZADOR.equals(perfil.getNome()));

        if (possuiOrganizador) {
            usuario.getPerfis().removeIf(perfil -> ROLE_ORGANIZADOR.equals(perfil.getNome()));
        } else {
            usuario.getPerfis().add(perfilOrganizador);
        }

        usuarioRepository.save(usuario);
        sessaoUsuarioService.expirarSessoesPorEmail(usuario.getEmail());
    }
}
