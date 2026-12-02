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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;

    public EventoService(EventoRepository eventoRepository,
                         CategoriaService categoriaService,
                         UsuarioService usuarioService) {
        this.eventoRepository = eventoRepository;
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
    }

    @Transactional(readOnly = true)
    public Page<Evento> listarPublicados(Long categoriaId, Pageable pageable) {
        if (categoriaId != null) {
            return eventoRepository.findByStatusAndCategoriaIdOrderByDataInicioAsc(
                    StatusEvento.PUBLICADO, categoriaId, pageable);
        }
        return eventoRepository.findByStatusOrderByDataInicioAsc(StatusEvento.PUBLICADO, pageable);
    }

    @Transactional(readOnly = true)
    public Evento buscarPublicoPorId(Long id) {
        Evento evento = buscarPorId(id);
        if (evento.getStatus() == StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Este evento ainda não está publicado.");
        }
        return evento;
    }

    @Transactional(readOnly = true)
    public List<Evento> listarPorOrganizador(String emailOrganizador) {
        Usuario organizador = usuarioService.buscarPorEmail(emailOrganizador);
        return eventoRepository.findByOrganizadorIdOrderByDataInicioDesc(organizador.getId());
    }

    @Transactional(readOnly = true)
    public Evento buscarDoOrganizador(Long eventoId, String emailOrganizador) {
        Evento evento = buscarPorId(eventoId);
        if (!UsuarioService.normalizarEmail(evento.getOrganizador().getEmail())
                .equals(UsuarioService.normalizarEmail(emailOrganizador))) {
            throw new AccessDeniedException("Você não tem permissão para acessar ou alterar este evento.");
        }
        return evento;
    }

    @Transactional
    public Evento criar(EventoDTO dto, String emailOrganizador) {
        validarPeriodo(dto.getDataInicio(), dto.getDataFim());

        Categoria categoria = categoriaService.buscarPorId(dto.getCategoriaId());
        Usuario organizador = usuarioService.buscarPorEmail(emailOrganizador);

        Evento evento = new Evento(
                dto.getTitulo().trim(),
                dto.getDescricao().trim(),
                dto.getLocal().trim(),
                dto.getDataInicio(),
                dto.getDataFim(),
                categoria,
                organizador
        );
        evento.setStatus(StatusEvento.RASCUNHO);

        return eventoRepository.save(evento);
    }

    @Transactional
    public Evento atualizar(Long eventoId, EventoDTO dto, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(eventoId, emailOrganizador);
        validarEventoNaoEncerrado(evento, "Eventos encerrados não podem ser editados.");
        validarPeriodo(dto.getDataInicio(), dto.getDataFim());
        validarAtividadesNoPeriodo(evento, dto.getDataInicio(), dto.getDataFim());

        Categoria categoria = categoriaService.buscarPorId(dto.getCategoriaId());

        evento.setTitulo(dto.getTitulo().trim());
        evento.setDescricao(dto.getDescricao().trim());
        evento.setLocal(dto.getLocal().trim());
        evento.setDataInicio(dto.getDataInicio());
        evento.setDataFim(dto.getDataFim());
        evento.setCategoria(categoria);

        return eventoRepository.save(evento);
    }

    @Transactional
    public void excluir(Long eventoId, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(eventoId, emailOrganizador);
        validarEventoNaoEncerrado(evento, "Eventos encerrados não podem ser excluídos.");
        eventoRepository.delete(evento);
    }

    @Transactional
    public Evento publicar(Long eventoId, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(eventoId, emailOrganizador);
        if (evento.getStatus() != StatusEvento.RASCUNHO) {
            throw new RegraNegocioException("Apenas eventos em rascunho podem ser publicados.");
        }
        if (evento.getAtividades().isEmpty()) {
            throw new RegraNegocioException("Cadastre pelo menos uma atividade antes de publicar o evento.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
        return eventoRepository.save(evento);
    }

    @Transactional
    public Evento encerrar(Long eventoId, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(eventoId, emailOrganizador);
        if (evento.getStatus() != StatusEvento.PUBLICADO) {
            throw new RegraNegocioException("Apenas eventos publicados podem ser encerrados.");
        }
        evento.setStatus(StatusEvento.ENCERRADO);
        return eventoRepository.save(evento);
    }

    private Evento buscarPorId(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
    }

    private void validarEventoNaoEncerrado(Evento evento, String mensagem) {
        if (evento.getStatus() == StatusEvento.ENCERRADO) {
            throw new RegraNegocioException(mensagem);
        }
    }

    private void validarPeriodo(LocalDateTime dataInicio, LocalDateTime dataFim) {
        if (dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data de término do evento não pode ser anterior à data de início.");
        }
    }

    private void validarAtividadesNoPeriodo(Evento evento, LocalDateTime novoInicio, LocalDateTime novoFim) {
        for (Atividade atividade : evento.getAtividades()) {
            if (atividade.getInicio().isBefore(novoInicio) || atividade.getFim().isAfter(novoFim)) {
                throw new RegraNegocioException(
                        "A atividade \"" + atividade.getTitulo() + "\" ficaria fora do novo período do evento.");
            }
        }
    }
}
