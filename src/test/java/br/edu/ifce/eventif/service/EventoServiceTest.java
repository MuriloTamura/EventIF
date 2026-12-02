package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.EventoDTO;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.EventoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private CategoriaService categoriaService;

    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private EventoService eventoService;

    @Test
    void deveCriarEventoComoRascunhoComSucesso() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(5);
        LocalDateTime fim = inicio.plusDays(2);

        EventoDTO dto = new EventoDTO();
        dto.setTitulo("Semana Tech");
        dto.setDescricao("Descrição");
        dto.setLocal("Auditório");
        dto.setDataInicio(inicio);
        dto.setDataFim(fim);
        dto.setCategoriaId(1L);

        Categoria categoria = new Categoria("Tecnologia");
        categoria.setId(1L);
        Usuario organizador = new Usuario("Organizador", "org@ifce.edu.br", "hash");

        when(categoriaService.buscarPorId(1L)).thenReturn(categoria);
        when(usuarioService.buscarPorEmail("org@ifce.edu.br")).thenReturn(organizador);
        when(eventoRepository.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));

        Evento evento = eventoService.criar(dto, "org@ifce.edu.br");

        assertEquals(StatusEvento.RASCUNHO, evento.getStatus());
        assertEquals("Semana Tech", evento.getTitulo());
    }

    @Test
    void deveLancarExcecaoQuandoDataFimAnteriorADataInicio() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(5);
        EventoDTO dto = new EventoDTO();
        dto.setTitulo("Semana Tech");
        dto.setDescricao("Descrição");
        dto.setLocal("Auditório");
        dto.setDataInicio(inicio);
        dto.setDataFim(inicio.minusHours(1));
        dto.setCategoriaId(1L);

        assertThrows(RegraNegocioException.class, () -> eventoService.criar(dto, "org@ifce.edu.br"));
    }

    @Test
    void deveLancarAccessDeniedQuandoOrganizadorDiferente() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(AccessDeniedException.class,
                () -> eventoService.buscarDoOrganizador(1L, "outro@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoAoPublicarEventoSemAtividades() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.RASCUNHO);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(RegraNegocioException.class,
                () -> eventoService.publicar(1L, "dono@ifce.edu.br"));
    }

    @Test
    void devePublicarEventoComAtividades() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.RASCUNHO);
        evento.getAtividades().add(new Atividade());

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));
        when(eventoRepository.save(any(Evento.class))).thenAnswer(inv -> inv.getArgument(0));

        Evento publicado = eventoService.publicar(1L, "dono@ifce.edu.br");

        assertEquals(StatusEvento.PUBLICADO, publicado.getStatus());
    }

    @Test
    void deveLancarExcecaoAoEncerrarEventoNaoPublicado() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.RASCUNHO);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(RegraNegocioException.class,
                () -> eventoService.encerrar(1L, "dono@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoAoPublicarEventoQueNaoEstaEmRascunho() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.PUBLICADO);
        evento.getAtividades().add(new Atividade());

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> eventoService.publicar(1L, "dono@ifce.edu.br"));
        assertEquals("Apenas eventos em rascunho podem ser publicados.", ex.getMessage());
    }

    @Test
    void deveLancarExcecaoAoAtualizarDatasDeixandoAtividadeForaDoPeriodo() {
        LocalDateTime inicioOriginal = LocalDateTime.now().plusDays(10).withHour(8).withMinute(0);
        LocalDateTime fimOriginal = inicioOriginal.plusDays(2).withHour(18).withMinute(0);

        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.RASCUNHO);
        evento.setDataInicio(inicioOriginal);
        evento.setDataFim(fimOriginal);

        Atividade atividade = new Atividade();
        atividade.setTitulo("Minicurso Spring Boot");
        atividade.setInicio(inicioOriginal.plusDays(1).withHour(14).withMinute(0));
        atividade.setFim(inicioOriginal.plusDays(1).withHour(18).withMinute(0));
        evento.getAtividades().add(atividade);

        EventoDTO dto = new EventoDTO();
        dto.setTitulo("Semana Tech");
        dto.setDescricao("Descrição");
        dto.setLocal("Auditório");
        dto.setDataInicio(inicioOriginal);
        dto.setDataFim(inicioOriginal.withHour(18).withMinute(0));
        dto.setCategoriaId(1L);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> eventoService.atualizar(1L, dto, "dono@ifce.edu.br"));
        assertTrue(ex.getMessage().contains("Minicurso Spring Boot"));
    }

    @Test
    void deveLancarExcecaoAoEditarEventoEncerrado() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(5);
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.ENCERRADO);

        EventoDTO dto = new EventoDTO();
        dto.setTitulo("Semana Tech");
        dto.setDescricao("Descrição");
        dto.setLocal("Auditório");
        dto.setDataInicio(inicio);
        dto.setDataFim(inicio.plusDays(1));
        dto.setCategoriaId(1L);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(RegraNegocioException.class,
                () -> eventoService.atualizar(1L, dto, "dono@ifce.edu.br"));
    }

    @Test
    void devePriorizarAccessDeniedAntesDeValidarEventoEncerrado() {
        LocalDateTime inicio = LocalDateTime.now().plusDays(5);
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.ENCERRADO);

        EventoDTO dto = new EventoDTO();
        dto.setTitulo("Semana Tech");
        dto.setDescricao("Descrição");
        dto.setLocal("Auditório");
        dto.setDataInicio(inicio);
        dto.setDataFim(inicio.plusDays(1));
        dto.setCategoriaId(1L);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(AccessDeniedException.class,
                () -> eventoService.atualizar(1L, dto, "invasor@ifce.edu.br"));
        assertThrows(AccessDeniedException.class,
                () -> eventoService.excluir(1L, "invasor@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoAoExcluirEventoEncerrado() {
        Usuario dono = new Usuario("Dono", "dono@ifce.edu.br", "hash");
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setOrganizador(dono);
        evento.setStatus(StatusEvento.ENCERRADO);

        when(eventoRepository.findById(1L)).thenReturn(Optional.of(evento));

        assertThrows(RegraNegocioException.class,
                () -> eventoService.excluir(1L, "dono@ifce.edu.br"));
    }

    @Test
    void deveLancarRecursoNaoEncontradoQuandoEventoNaoExiste() {
        when(eventoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> eventoService.buscarDoOrganizador(999L, "dono@ifce.edu.br"));
    }
}
