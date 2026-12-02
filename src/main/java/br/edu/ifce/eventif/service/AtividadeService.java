package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.dto.AtividadeDTO;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final EventoService eventoService;

    public AtividadeService(AtividadeRepository atividadeRepository, EventoService eventoService) {
        this.atividadeRepository = atividadeRepository;
        this.eventoService = eventoService;
    }

    @Transactional(readOnly = true)
    public List<Atividade> listarPorEvento(Long eventoId) {
        return atividadeRepository.findByEventoIdOrderByInicioAsc(eventoId);
    }

    @Transactional(readOnly = true)
    public Atividade buscarPorId(Long atividadeId) {
        return atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
    }

    @Transactional
    public Atividade buscarPorIdParaAtualizacao(Long atividadeId) {
        return atividadeRepository.findByIdForUpdate(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
    }

    @Transactional(readOnly = true)
    public Atividade buscarDoOrganizador(Long atividadeId, String emailOrganizador) {
        Atividade atividade = buscarPorId(atividadeId);
        eventoService.buscarDoOrganizador(atividade.getEvento().getId(), emailOrganizador);
        return atividade;
    }

    @Transactional
    public Atividade criar(Long eventoId, AtividadeDTO dto, String emailOrganizador) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, emailOrganizador);
        validarEventoNaoEncerrado(evento);
        validarPeriodoAtividade(dto, evento);

        Atividade atividade = new Atividade();
        aplicarDados(atividade, dto);
        atividade.setEvento(evento);

        return atividadeRepository.save(atividade);
    }

    @Transactional
    public Atividade atualizar(Long atividadeId, AtividadeDTO dto, String emailOrganizador) {
        Atividade atividade = buscarDoOrganizador(atividadeId, emailOrganizador);
        validarEventoNaoEncerrado(atividade.getEvento());
        validarPeriodoAtividade(dto, atividade.getEvento());

        if (dto.getVagas() < atividade.getInscricoes().size()) {
            throw new RegraNegocioException("O número de vagas não pode ser menor que o total de inscritos atuais.");
        }

        aplicarDados(atividade, dto);
        return atividadeRepository.save(atividade);
    }

    @Transactional
    public void excluir(Long atividadeId, String emailOrganizador) {
        Atividade atividade = buscarDoOrganizador(atividadeId, emailOrganizador);
        validarEventoNaoEncerrado(atividade.getEvento());
        atividade.getEvento().getAtividades().remove(atividade);
        atividadeRepository.delete(atividade);
    }

    private void validarEventoNaoEncerrado(Evento evento) {
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("Não é possível alterar atividades de um evento encerrado.");
        }
    }

    private void validarPeriodoAtividade(AtividadeDTO dto, Evento evento) {
        if (!dto.getFim().isAfter(dto.getInicio())) {
            throw new RegraNegocioException("O horário de término da atividade deve ser posterior ao início.");
        }
        if (dto.getInicio().isBefore(evento.getDataInicio()) || dto.getFim().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("O período da atividade deve estar dentro do período do evento.");
        }
    }

    private void aplicarDados(Atividade atividade, AtividadeDTO dto) {
        atividade.setTitulo(dto.getTitulo().trim());
        atividade.setTipo(dto.getTipo());
        atividade.setMinistrante(dto.getMinistrante().trim());
        atividade.setInicio(dto.getInicio());
        atividade.setFim(dto.getFim());
        atividade.setCargaHoraria(dto.getCargaHoraria());
        atividade.setVagas(dto.getVagas());
    }
}
