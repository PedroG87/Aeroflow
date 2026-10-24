package br.com.aeroflow.controller;

import br.com.aeroflow.form.CadastroUsuario;
import br.com.aeroflow.security.UsuarioAutenticado;
import br.com.aeroflow.service.*;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;

@Controller
public class ContaController {
    private final UsuarioService usuarios;
    private final FavoritoService favoritos;

    public ContaController(UsuarioService usuarios, FavoritoService favoritos) {
        this.usuarios = usuarios;
        this.favoritos = favoritos;
    }

    @InitBinder("cadastroUsuario")
    public void camposDoCadastro(WebDataBinder binder) {
        binder.setAllowedFields("nome", "email", "senha", "confirmacaoSenha");
    }

    @GetMapping("/login")
    public String login() { return "conta/login"; }

    @GetMapping("/cadastro")
    public String cadastro(Model model) {
        model.addAttribute("cadastroUsuario", new CadastroUsuario());
        return "conta/cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute CadastroUsuario cadastroUsuario, BindingResult erros) {
        if (!erros.hasFieldErrors("email") && usuarios.emailExiste(cadastroUsuario.getEmail())) {
            erros.rejectValue("email", "duplicado", "Já existe uma conta com este e-mail.");
        }
        if (erros.hasErrors()) return "conta/cadastro";
        try {
            usuarios.cadastrar(cadastroUsuario);
        } catch (DataIntegrityViolationException erro) {
            erros.rejectValue("email", "duplicado", "Já existe uma conta com este e-mail.");
            return "conta/cadastro";
        }
        return "redirect:/login?cadastrado";
    }

    @GetMapping("/entrar")
    public String destino(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return switch (usuario.getPerfil()) {
            case ADMIN -> "redirect:/admin/usuarios";
            case OPERADOR -> "redirect:/operacao";
            case USUARIO -> "redirect:/minha-conta";
        };
    }

    @GetMapping("/minha-conta")
    public String minhaConta(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("favoritos", favoritos.listar(usuario.getId()));
        return "conta/minha-conta";
    }

    @RequestMapping("/acesso-negado")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String acessoNegado() { return "conta/acesso-negado"; }
}
