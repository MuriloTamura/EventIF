package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.model.enums.StatusEvento;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeService atividadeService;
    private final EventoService eventoService;
    private final UsuarioService usuarioService;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            AtividadeService atividadeService,
                            EventoService eventoService,
                            UsuarioService usuarioService) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeService = atividadeService;
        this.eventoService = eventoService;
        this.usuarioService = usuarioService;
    }

    @Transactional
    public Inscricao inscrever(Long atividadeId, String emailParticipante) {
        Usuario usuario = usuarioService.buscarPorEmail(emailParticipante);
        Atividade atividade = atividadeService.buscarPorIdParaAtualizacao(atividadeId);

        if (atividade.getEvento().getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Inscrições só são permitidas em eventos publicados.");
        }

        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuario.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito nesta atividade.");
        }

        if (inscricaoRepository.countByAtividadeId(atividadeId) >= atividade.getVagas()) {
            throw new RegraNegocioException("Não há mais vagas disponíveis para esta atividade.");
        }

        List<Inscricao> inscricoesExistentes = inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(usuario.getId());
        for (Inscricao existente : inscricoesExistentes) {
            Atividade outra = existente.getAtividade();
            if (outra.getInicio().isBefore(atividade.getFim()) && outra.getFim().isAfter(atividade.getInicio())) {
                throw new RegraNegocioException(
                        "Você já está inscrito em outra atividade com horário sobreposto: " + outra.getTitulo());
            }
        }

        Inscricao inscricao = new Inscricao(usuario, atividade);
        inscricao.setDataHora(LocalDateTime.now());
        inscricao.setPresente(false);

        return inscricaoRepository.save(inscricao);
    }

    @Transactional
    public void cancelar(Long inscricaoId, String emailParticipante) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RegraNegocioException("Inscrição não encontrada."));

        if (!UsuarioService.normalizarEmail(inscricao.getUsuario().getEmail())
                .equals(UsuarioService.normalizarEmail(emailParticipante))) {
            throw new AccessDeniedException("Você não pode cancelar a inscrição de outro participante.");
        }

        if (!LocalDateTime.now().isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraNegocioException("O cancelamento só é permitido antes do início da atividade.");
        }

        inscricao.getAtividade().getInscricoes().remove(inscricao);
        inscricaoRepository.delete(inscricao);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarMinhasInscricoes(String emailParticipante) {
        Usuario usuario = usuarioService.buscarPorEmail(emailParticipante);
        return inscricaoRepository.findByUsuarioIdOrderByDataHoraDesc(usuario.getId());
    }

    @Transactional(readOnly = true)
    public List<Inscricao> listarInscritosPorAtividade(Long atividadeId, String emailOrganizador) {
        atividadeService.buscarDoOrganizador(atividadeId, emailOrganizador);
        return inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
    }

    @Transactional
    public void registrarPresencas(Long atividadeId, List<Long> inscricoesPresentesIds, String emailOrganizador) {
        atividadeService.buscarDoOrganizador(atividadeId, emailOrganizador);

        Set<Long> idsPresentes = inscricoesPresentesIds != null
                ? new HashSet<>(inscricoesPresentesIds)
                : Set.of();

        List<Inscricao> inscricoes = inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
        for (Inscricao inscricao : inscricoes) {
            inscricao.setPresente(idsPresentes.contains(inscricao.getId()));
        }

        inscricaoRepository.saveAll(inscricoes);
    }

    @Transactional(readOnly = true)
    public List<Inscricao> buscarInscricoesParaCertificado(Long eventoId, String emailParticipante) {
        Usuario usuario = usuarioService.buscarPorEmail(emailParticipante);
        Evento evento = eventoService.buscarPublicoPorId(eventoId);

        if (evento.getStatus() != StatusEvento.ENCERRADO) {
            throw new RegraNegocioException("O certificado só fica disponível após o encerramento do evento.");
        }

        List<Inscricao> presentes = inscricaoRepository
                .findByUsuarioIdAndAtividadeEventoIdAndPresenteTrue(usuario.getId(), eventoId);

        if (presentes.isEmpty()) {
            throw new RegraNegocioException("Você não possui presença registrada em nenhuma atividade deste evento.");
        }

        return presentes;
    }
}
