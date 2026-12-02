package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.dto.AtividadeDTO;
import br.edu.ifce.eventif.dto.EventoDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.enums.TipoAtividade;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/organizador")
public class OrganizadorController {

    private final EventoService eventoService;
    private final AtividadeService atividadeService;
    private final CategoriaService categoriaService;
    private final InscricaoService inscricaoService;

    public OrganizadorController(EventoService eventoService,
                                 AtividadeService atividadeService,
                                 CategoriaService categoriaService,
                                 InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.atividadeService = atividadeService;
        this.categoriaService = categoriaService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/eventos")
    public String listarEventos(Principal principal, Model model) {
        model.addAttribute("eventos", eventoService.listarPorOrganizador(principal.getName()));
        return "organizador/eventos";
    }

    @GetMapping("/eventos/novo")
    public String novoEvento(Model model) {
        if (!model.containsAttribute("evento")) {
            model.addAttribute("evento", new EventoDTO());
        }
        model.addAttribute("categorias", categoriaService.listarTodas());
        return "organizador/evento-form";
    }

    @GetMapping("/eventos/{id}/editar")
    public String editarEvento(@PathVariable Long id, Principal principal, Model model) {
        Evento evento = eventoService.buscarDoOrganizador(id, principal.getName());
        model.addAttribute("evento", converterParaEventoDTO(evento));
        model.addAttribute("categorias", categoriaService.listarTodas());
        return "organizador/evento-form";
    }

    @PostMapping("/eventos")
    public String salvarEvento(@Valid @ModelAttribute("evento") EventoDTO dto,
                               BindingResult result,
                               Principal principal,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }

        try {
            if (dto.getId() == null) {
                eventoService.criar(dto, principal.getName());
            } else {
                eventoService.atualizar(dto.getId(), dto, principal.getName());
            }
        } catch (RegraNegocioException e) {
            model.addAttribute("erro", e.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "organizador/evento-form";
        }

        redirectAttributes.addFlashAttribute("sucesso", "Evento salvo com sucesso!");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/publicar")
    public String publicarEvento(@PathVariable Long id,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        eventoService.publicar(id, principal.getName());
        redirectAttributes.addFlashAttribute("sucesso", "Evento publicado com sucesso!");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/encerrar")
    public String encerrarEvento(@PathVariable Long id,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        eventoService.encerrar(id, principal.getName());
        redirectAttributes.addFlashAttribute("sucesso", "Evento encerrado com sucesso!");
        return "redirect:/organizador/eventos";
    }

    @PostMapping("/eventos/{id}/excluir")
    public String excluirEvento(@PathVariable Long id,
                                Principal principal,
                                RedirectAttributes redirectAttributes) {
        eventoService.excluir(id, principal.getName());
        redirectAttributes.addFlashAttribute("sucesso", "Evento excluído com sucesso!");
        return "redirect:/organizador/eventos";
    }

    @GetMapping("/eventos/{eventoId}/atividades")
    public String listarAtividades(@PathVariable Long eventoId,
                                   @RequestParam(required = false) Long editarAtividadeId,
                                   Principal principal,
                                   Model model) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, principal.getName());
        carregarDadosAtividades(model, evento);

        if (editarAtividadeId != null) {
            Atividade atv = atividadeService.buscarDoOrganizador(editarAtividadeId, principal.getName());
            model.addAttribute("atividade", converterParaAtividadeDTO(atv));
        } else if (!model.containsAttribute("atividade")) {
            model.addAttribute("atividade", new AtividadeDTO());
        }

        return "organizador/atividades";
    }

    @PostMapping("/eventos/{eventoId}/atividades")
    public String salvarAtividade(@PathVariable Long eventoId,
                                  @Valid @ModelAttribute("atividade") AtividadeDTO dto,
                                  BindingResult result,
                                  Principal principal,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            Evento evento = eventoService.buscarDoOrganizador(eventoId, principal.getName());
            carregarDadosAtividades(model, evento);
            return "organizador/atividades";
        }

        try {
            if (dto.getId() == null) {
                atividadeService.criar(eventoId, dto, principal.getName());
            } else {
                atividadeService.atualizar(dto.getId(), dto, principal.getName());
            }
        } catch (RegraNegocioException e) {
            Evento evento = eventoService.buscarDoOrganizador(eventoId, principal.getName());
            carregarDadosAtividades(model, evento);
            model.addAttribute("erro", e.getMessage());
            return "organizador/atividades";
        }

        redirectAttributes.addFlashAttribute("sucesso", "Atividade salva com sucesso!");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @PostMapping("/eventos/{eventoId}/atividades/{atividadeId}/excluir")
    public String excluirAtividade(@PathVariable Long eventoId,
                                   @PathVariable Long atividadeId,
                                   Principal principal,
                                   RedirectAttributes redirectAttributes) {
        atividadeService.excluir(atividadeId, principal.getName());
        redirectAttributes.addFlashAttribute("sucesso", "Atividade excluída com sucesso!");
        return "redirect:/organizador/eventos/" + eventoId + "/atividades";
    }

    @GetMapping("/atividades/{atividadeId}/inscritos")
    public String listarInscritos(@PathVariable Long atividadeId,
                                  Principal principal,
                                  Model model) {
        Atividade atividade = atividadeService.buscarDoOrganizador(atividadeId, principal.getName());
        List<Inscricao> inscricoes = inscricaoService.listarInscritosPorAtividade(atividadeId, principal.getName());

        model.addAttribute("atividade", atividade);
        model.addAttribute("inscricoes", inscricoes);
        return "organizador/inscritos";
    }

    @PostMapping("/atividades/{atividadeId}/presencas")
    public String registrarPresencas(@PathVariable Long atividadeId,
                                     @RequestParam(value = "presentesIds", required = false) List<Long> presentesIds,
                                     Principal principal,
                                     RedirectAttributes redirectAttributes) {
        inscricaoService.registrarPresencas(atividadeId, presentesIds, principal.getName());
        redirectAttributes.addFlashAttribute("sucesso", "Presenças registradas com sucesso!");
        return "redirect:/organizador/atividades/" + atividadeId + "/inscritos";
    }

    private void carregarDadosAtividades(Model model, Evento evento) {
        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividadeService.listarPorEvento(evento.getId()));
        model.addAttribute("tipos", TipoAtividade.values());
    }

    private EventoDTO converterParaEventoDTO(Evento evento) {
        EventoDTO dto = new EventoDTO();
        dto.setId(evento.getId());
        dto.setTitulo(evento.getTitulo());
        dto.setDescricao(evento.getDescricao());
        dto.setLocal(evento.getLocal());
        dto.setDataInicio(evento.getDataInicio());
        dto.setDataFim(evento.getDataFim());
        dto.setCategoriaId(evento.getCategoria().getId());
        return dto;
    }

    private AtividadeDTO converterParaAtividadeDTO(Atividade atv) {
        AtividadeDTO dto = new AtividadeDTO();
        dto.setId(atv.getId());
        dto.setTitulo(atv.getTitulo());
        dto.setTipo(atv.getTipo());
        dto.setMinistrante(atv.getMinistrante());
        dto.setInicio(atv.getInicio());
        dto.setFim(atv.getFim());
        dto.setCargaHoraria(atv.getCargaHoraria());
        dto.setVagas(atv.getVagas());
        return dto;
    }
}
