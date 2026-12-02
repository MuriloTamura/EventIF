package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InscricaoServiceTest {

    @Mock
    private InscricaoRepository inscricaoRepository;

    @Mock
    private AtividadeService atividadeService;

    @Mock
    private EventoService eventoService;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private InscricaoService inscricaoService;

    @Test
    void deveInscreverParticipanteComSucesso() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 20,
                LocalDateTime.now().plusDays(5), LocalDateTime.now().plusDays(5).plusHours(2));

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(atividadeService.buscarPorIdParaAtualizacao(10L)).thenReturn(atividade);
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 10L)).thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(10L)).thenReturn(5L);
        when(inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(1L)).thenReturn(List.of());
        when(inscricaoRepository.save(any(Inscricao.class))).thenAnswer(inv -> inv.getArgument(0));

        Inscricao salva = inscricaoService.inscrever(10L, "aluno@ifce.edu.br");

        assertEquals(usuario, salva.getUsuario());
        assertEquals(atividade, salva.getAtividade());
        assertFalse(salva.isPresente());
    }

    @Test
    void deveLancarExcecaoQuandoEventoNaoPublicado() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.RASCUNHO, 20,
                LocalDateTime.now().plusDays(5), LocalDateTime.now().plusDays(5).plusHours(2));

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(atividadeService.buscarPorIdParaAtualizacao(10L)).thenReturn(atividade);

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.inscrever(10L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoQuandoJaInscritoNaAtividade() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 20,
                LocalDateTime.now().plusDays(5), LocalDateTime.now().plusDays(5).plusHours(2));

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(atividadeService.buscarPorIdParaAtualizacao(10L)).thenReturn(atividade);
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 10L)).thenReturn(true);

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.inscrever(10L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoQuandoSemVagasDisponiveis() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 10,
                LocalDateTime.now().plusDays(5), LocalDateTime.now().plusDays(5).plusHours(2));

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(atividadeService.buscarPorIdParaAtualizacao(10L)).thenReturn(atividade);
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 10L)).thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(10L)).thenReturn(10L);

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.inscrever(10L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoQuandoChoqueDeHorario() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(5).withHour(14).withMinute(0);
        LocalDateTime fim = inicio.plusHours(2);

        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade nova = criarAtividade(10L, StatusEvento.PUBLICADO, 20, inicio, fim);

        Atividade existente = criarAtividade(11L, StatusEvento.PUBLICADO, 20,
                inicio.plusMinutes(30), fim.plusMinutes(30));
        existente.setTitulo("Oficina Conflitante");
        Inscricao inscricaoExistente = new Inscricao(usuario, existente);

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(atividadeService.buscarPorIdParaAtualizacao(10L)).thenReturn(nova);
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 10L)).thenReturn(false);
        when(inscricaoRepository.countByAtividadeId(10L)).thenReturn(0L);
        when(inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(1L))
                .thenReturn(List.of(inscricaoExistente));

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.inscrever(10L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveCancelarInscricaoAntesDoInicio() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 20,
                LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(2).plusHours(2));
        Inscricao inscricao = new Inscricao(usuario, atividade);
        inscricao.setId(99L);

        when(inscricaoRepository.findById(99L)).thenReturn(Optional.of(inscricao));

        inscricaoService.cancelar(99L, "aluno@ifce.edu.br");

        verify(inscricaoRepository).delete(inscricao);
    }

    @Test
    void deveLancarAccessDeniedAoCancelarInscricaoDeOutroParticipante() {
        Usuario dono = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 20,
                LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(2).plusHours(2));
        Inscricao inscricao = new Inscricao(dono, atividade);
        inscricao.setId(99L);

        when(inscricaoRepository.findById(99L)).thenReturn(Optional.of(inscricao));

        assertThrows(AccessDeniedException.class,
                () -> inscricaoService.cancelar(99L, "outro@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoAoCancelarAposInicioDaAtividade() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Atividade atividade = criarAtividade(10L, StatusEvento.PUBLICADO, 20,
                LocalDateTime.now().minusMinutes(10), LocalDateTime.now().plusHours(2));
        Inscricao inscricao = new Inscricao(usuario, atividade);
        inscricao.setId(99L);

        when(inscricaoRepository.findById(99L)).thenReturn(Optional.of(inscricao));

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.cancelar(99L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveBuscarInscricoesParaCertificadoComSucesso() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Evento evento = new Evento();
        evento.setId(5L);
        evento.setStatus(StatusEvento.ENCERRADO);

        Inscricao presente = new Inscricao(usuario, new Atividade());
        presente.setPresente(true);

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(eventoService.buscarPublicoPorId(5L)).thenReturn(evento);
        when(inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(1L, 5L))
                .thenReturn(List.of(presente));

        List<Inscricao> resultado = inscricaoService.buscarInscricoesParaCertificado(5L, "aluno@ifce.edu.br");

        assertEquals(1, resultado.size());
    }

    @Test
    void deveLancarExcecaoParaCertificadoQuandoEventoNaoEncerrado() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Evento evento = new Evento();
        evento.setId(5L);
        evento.setStatus(StatusEvento.PUBLICADO);

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(eventoService.buscarPublicoPorId(5L)).thenReturn(evento);

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.buscarInscricoesParaCertificado(5L, "aluno@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoParaCertificadoQuandoSemPresenca() {
        Usuario usuario = criarUsuario(1L, "aluno@ifce.edu.br");
        Evento evento = new Evento();
        evento.setId(5L);
        evento.setStatus(StatusEvento.ENCERRADO);

        when(usuarioService.buscarPorEmail("aluno@ifce.edu.br")).thenReturn(usuario);
        when(eventoService.buscarPublicoPorId(5L)).thenReturn(evento);
        when(inscricaoRepository.findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(1L, 5L))
                .thenReturn(List.of());

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.buscarInscricoesParaCertificado(5L, "aluno@ifce.edu.br"));
    }

    private Usuario criarUsuario(Long id, String email) {
        Usuario usuario = new Usuario("Aluno", email, "hash");
        usuario.setId(id);
        return usuario;
    }

    private Atividade criarAtividade(Long id, StatusEvento status, int vagas,
                                     LocalDateTime inicio, LocalDateTime fim) {
        Evento evento = new Evento();
        evento.setId(100L);
        evento.setStatus(status);

        Atividade atividade = new Atividade();
        atividade.setId(id);
        atividade.setTitulo("Atividade Teste");
        atividade.setVagas(vagas);
        atividade.setInicio(inicio);
        atividade.setFim(fim);
        atividade.setEvento(evento);
        return atividade;
    }
}
