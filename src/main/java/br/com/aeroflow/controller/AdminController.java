package br.com.aeroflow.controller;

import br.com.aeroflow.model.Perfil;
import br.com.aeroflow.security.UsuarioAutenticado;
import br.com.aeroflow.service.UsuarioService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminController {
    private final UsuarioService usuarios;
    public AdminController(UsuarioService usuarios) { this.usuarios = usuarios; }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarios.listar());
        model.addAttribute("perfis", Perfil.values());
        return "admin/usuarios";
    }

    @PostMapping("/{id}/perfil")
    public String alterarPerfil(@PathVariable Long id, @RequestParam Perfil perfil,
            @AuthenticationPrincipal UsuarioAutenticado atual, RedirectAttributes redirect) {
        try {
            usuarios.alterarPerfil(id, perfil, atual.getId());
            redirect.addFlashAttribute("mensagem", "Perfil atualizado com sucesso.");
        } catch (IllegalArgumentException erro) {
            redirect.addFlashAttribute("erro", erro.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
