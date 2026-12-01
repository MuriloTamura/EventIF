package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.EventoService;
import br.edu.ifce.eventif.service.InscricaoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class PublicoController {

    private final EventoService eventoService;
    private final CategoriaService categoriaService;
    private final AtividadeService atividadeService;
    private final InscricaoService inscricaoService;

    public PublicoController(EventoService eventoService,
                             CategoriaService categoriaService,
                             AtividadeService atividadeService,
                             InscricaoService inscricaoService) {
        this.eventoService = eventoService;
        this.categoriaService = categoriaService;
        this.atividadeService = atividadeService;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/")
    public String index(@RequestParam(required = false) Long categoriaId,
                        @PageableDefault(size = 6) Pageable pageable,
                        Model model) {
        Page<Evento> eventos = eventoService.listarPublicados(categoriaId, pageable);
        List<Categoria> categorias = categoriaService.listarTodas();

        model.addAttribute("eventos", eventos);
        model.addAttribute("categorias", categorias);
        model.addAttribute("categoriaId", categoriaId);

        return "index";
    }

    @GetMapping("/eventos/{id}")
    public String detalhes(@PathVariable Long id, Principal principal, Model model) {
        Evento evento = eventoService.buscarPublicoPorId(id);
        List<Atividade> atividades = atividadeService.listarPorEvento(id);

        Set<Long> atividadesInscritasIds = Set.of();
        if (principal != null) {
            atividadesInscritasIds = inscricaoService.listarMinhasInscricoes(principal.getName()).stream()
                    .map(Inscricao::getAtividade)
                    .map(Atividade::getId)
                    .collect(Collectors.toSet());
        }

        model.addAttribute("evento", evento);
        model.addAttribute("atividades", atividades);
        model.addAttribute("atividadesInscritasIds", atividadesInscritasIds);

        return "eventos/detalhes";
    }
}
