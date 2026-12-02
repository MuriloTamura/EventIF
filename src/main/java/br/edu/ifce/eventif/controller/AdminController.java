package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.dto.CategoriaDTO;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.model.Categoria;
import br.edu.ifce.eventif.service.CategoriaService;
import br.edu.ifce.eventif.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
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

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final UserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AdminController(CategoriaService categoriaService,
                           UsuarioService usuarioService,
                           UserDetailsService userDetailsService) {
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/categorias")
    public String listarCategorias(@RequestParam(required = false) Long editarId, Model model) {
        model.addAttribute("categorias", categoriaService.listarTodas());

        if (editarId != null) {
            Categoria categoria = categoriaService.buscarPorId(editarId);
            model.addAttribute("categoria", new CategoriaDTO(categoria.getId(), categoria.getNome()));
        } else if (!model.containsAttribute("categoria")) {
            model.addAttribute("categoria", new CategoriaDTO());
        }

        return "admin/categorias";
    }

    @PostMapping("/categorias")
    public String salvarCategoria(@Valid @ModelAttribute("categoria") CategoriaDTO dto,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }

        try {
            categoriaService.salvar(dto);
        } catch (RegraNegocioException e) {
            model.addAttribute("erro", e.getMessage());
            model.addAttribute("categorias", categoriaService.listarTodas());
            return "admin/categorias";
        }

        redirectAttributes.addFlashAttribute("sucesso", "Categoria salva com sucesso!");
        return "redirect:/admin/categorias";
    }

    @PostMapping("/categorias/{id}/excluir")
    public String excluirCategoria(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        categoriaService.excluir(id);
        redirectAttributes.addFlashAttribute("sucesso", "Categoria excluída com sucesso!");
        return "redirect:/admin/categorias";
    }

    @GetMapping("/usuarios")
    public String listarUsuarios(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        return "admin/usuarios";
    }

    @PostMapping("/usuarios/{id}/alternar-organizador")
    public String alternarPerfilOrganizador(@PathVariable Long id,
                                            Principal principal,
                                            HttpServletRequest request,
                                            HttpServletResponse response,
                                            RedirectAttributes redirectAttributes) {
        usuarioService.alternarPerfilOrganizador(id);

        if (principal != null) {
            UserDetails userDetails = userDetailsService.loadUserByUsername(principal.getName());
            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);
        }

        redirectAttributes.addFlashAttribute("sucesso", "Perfil de organizador atualizado com sucesso!");
        return "redirect:/admin/usuarios";
    }
}
