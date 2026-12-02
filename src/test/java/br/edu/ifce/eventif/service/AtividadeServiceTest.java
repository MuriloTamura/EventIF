package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.AtividadeDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtividadeServiceTest {

    @Mock
    private AtividadeRepository atividadeRepository;

    @Mock
    private EventoService eventoService;

    @InjectMocks
    private AtividadeService atividadeService;

    @Test
    void deveCriarAtividadeDentroDoPeriodoDoEvento() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10);
        LocalDateTime fimEvento = inicioEvento.plusDays(2);

        Evento evento = new Evento();
        evento.setId(1L);
        evento.setDataInicio(inicioEvento);
        evento.setDataFim(fimEvento);

        AtividadeDTO dto = criarDtoValido(inicioEvento.plusHours(1), inicioEvento.plusHours(3), 30);

        when(eventoService.buscarDoOrganizador(1L, "org@ifce.edu.br")).thenReturn(evento);
        when(atividadeRepository.save(any(Atividade.class))).thenAnswer(inv -> inv.getArgument(0));

        Atividade criada = atividadeService.criar(1L, dto, "org@ifce.edu.br");

        assertEquals("Palestra IA", criada.getTitulo());
        assertEquals(30, criada.getVagas());
    }

    @Test
    void deveLancarExcecaoQuandoFimNaoPosteriorAoInicio() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10);
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setDataInicio(inicioEvento);
        evento.setDataFim(inicioEvento.plusDays(2));

        AtividadeDTO dto = criarDtoValido(inicioEvento.plusHours(2), inicioEvento.plusHours(2), 30);

        when(eventoService.buscarDoOrganizador(1L, "org@ifce.edu.br")).thenReturn(evento);

        assertThrows(RegraNegocioException.class,
                () -> atividadeService.criar(1L, dto, "org@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoQuandoAtividadeForaDoPeriodoDoEvento() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10);
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setDataInicio(inicioEvento);
        evento.setDataFim(inicioEvento.plusDays(1));

        AtividadeDTO dto = criarDtoValido(inicioEvento.minusHours(2), inicioEvento.plusHours(1), 30);

        when(eventoService.buscarDoOrganizador(1L, "org@ifce.edu.br")).thenReturn(evento);

        assertThrows(RegraNegocioException.class,
                () -> atividadeService.criar(1L, dto, "org@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoQuandoVagasMenoresQueInscritosAtuais() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10);
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setDataInicio(inicioEvento);
        evento.setDataFim(inicioEvento.plusDays(2));

        Atividade atividade = new Atividade();
        atividade.setId(5L);
        atividade.setEvento(evento);
        atividade.getInscricoes().add(new Inscricao());
        atividade.getInscricoes().add(new Inscricao());

        AtividadeDTO dto = criarDtoValido(inicioEvento.plusHours(1), inicioEvento.plusHours(3), 1);

        when(atividadeRepository.findById(5L)).thenReturn(Optional.of(atividade));
        when(eventoService.buscarDoOrganizador(1L, "org@ifce.edu.br")).thenReturn(evento);

        assertThrows(RegraNegocioException.class,
                () -> atividadeService.atualizar(5L, dto, "org@ifce.edu.br"));
    }

    @Test
    void deveLancarExcecaoAoCriarAtividadeEmEventoEncerrado() {
        LocalDateTime inicioEvento = LocalDateTime.now().plusDays(10);
        Evento evento = new Evento();
        evento.setId(1L);
        evento.setStatus(StatusEvento.ENCERRADO);
        evento.setDataInicio(inicioEvento);
        evento.setDataFim(inicioEvento.plusDays(2));

        AtividadeDTO dto = criarDtoValido(inicioEvento.plusHours(1), inicioEvento.plusHours(3), 30);

        when(eventoService.buscarDoOrganizador(1L, "org@ifce.edu.br")).thenReturn(evento);

        assertThrows(RegraNegocioException.class,
                () -> atividadeService.criar(1L, dto, "org@ifce.edu.br"));
    }

    private AtividadeDTO criarDtoValido(LocalDateTime inicio, LocalDateTime fim, int vagas) {
        AtividadeDTO dto = new AtividadeDTO();
        dto.setTitulo("Palestra IA");
        dto.setTipo(TipoAtividade.PALESTRA);
        dto.setMinistrante("Prof. Silva");
        dto.setInicio(inicio);
        dto.setFim(fim);
        dto.setCargaHoraria(2);
        dto.setVagas(vagas);
        return dto;
    }
}
