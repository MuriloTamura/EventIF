package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Atividade;
import br.edu.ifce.eventif.model.Evento;
import br.edu.ifce.eventif.model.Inscricao;
import br.edu.ifce.eventif.model.Usuario;
import br.edu.ifce.eventif.service.AtividadeService;
import br.edu.ifce.eventif.service.InscricaoService;
import br.edu.ifce.eventif.service.UsuarioService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/participante")
public class ParticipanteController {

    private final InscricaoService inscricaoService;
    private final AtividadeService atividadeService;
    private final UsuarioService usuarioService;

    public ParticipanteController(InscricaoService inscricaoService,
                                  AtividadeService atividadeService,
                                  UsuarioService usuarioService) {
        this.inscricaoService = inscricaoService;
        this.atividadeService = atividadeService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/inscricoes/{atividadeId}")
    public String inscrever(@PathVariable Long atividadeId,
                            Principal principal,
                            RedirectAttributes redirectAttributes) {
        Atividade atividade = atividadeService.buscarPorId(atividadeId);
        Long eventoId = atividade.getEvento().getId();

        try {
            inscricaoService.inscrever(atividadeId, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição realizada com sucesso!");
        } catch (RegraNegocioException e) {
            redirectAttributes.addFlashAttribute("erro", e.getMessage());
        }

        return "redirect:/eventos/" + eventoId;
    }

    @GetMapping("/inscricoes")
    public String listarMinhasInscricoes(Principal principal, Model model) {
        model.addAttribute("inscricoes", inscricaoService.listarMinhasInscricoes(principal.getName()));
        return "participante/inscricoes";
    }

    @PostMapping("/inscricoes/{inscricaoId}/cancelar")
    public String cancelar(@PathVariable Long inscricaoId,
                           Principal principal,
                           RedirectAttributes redirectAttributes) {
        try {
            inscricaoService.cancelar(inscricaoId, principal.getName());
            redirectAttributes.addFlashAttribute("sucesso", "Inscrição cancelada com sucesso!");
        } catch (RegraNegocioException e) {
            redirectAttributes.addFlashAttribute("erro", e.getMessage());
        }

        return "redirect:/participante/inscricoes";
    }

    @GetMapping("/eventos/{eventoId}/certificado")
    public String emitirCertificado(@PathVariable Long eventoId,
                                    Principal principal,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        try {
            List<Inscricao> presentes = inscricaoService.buscarInscricoesParaCertificado(eventoId, principal.getName());
            Usuario usuario = usuarioService.buscarPorEmail(principal.getName());
            Evento evento = presentes.get(0).getAtividade().getEvento();
            int cargaHorariaTotal = presentes.stream()
                    .mapToInt(i -> i.getAtividade().getCargaHoraria())
                    .sum();

            model.addAttribute("usuario", usuario);
            model.addAttribute("evento", evento);
            model.addAttribute("inscricoesPresentes", presentes);
            model.addAttribute("cargaHorariaTotal", cargaHorariaTotal);
            model.addAttribute("dataEmissao", LocalDate.now());

            return "participante/certificado";
        } catch (RegraNegocioException e) {
            redirectAttributes.addFlashAttribute("erro", e.getMessage());
            return "redirect:/participante/inscricoes";
        }
    }
}
