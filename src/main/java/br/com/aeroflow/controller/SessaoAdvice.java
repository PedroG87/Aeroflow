package br.com.aeroflow.controller;

import br.com.aeroflow.security.UsuarioAutenticado;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice
public class SessaoAdvice {
    public record UsuarioVisivel(Long id, String nome, String email, String perfil) { }

    @ModelAttribute
    public void dadosDaSessao(Authentication auth, Model model) {
        boolean conectado = auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
        boolean admin = conectado && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean operador = conectado && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_OPERADOR"));
        UsuarioVisivel usuario = null;
        if (conectado) {
            if (auth.getPrincipal() instanceof UsuarioAutenticado p) {
                usuario = new UsuarioVisivel(p.getId(), p.getNome(), p.getUsername(), p.getPerfil().getDescricao());
            } else {
                usuario = new UsuarioVisivel(null, auth.getName(), auth.getName(),
                        admin ? "Administrador" : operador ? "Operador" : "Usuário");
            }
        }
        model.addAttribute("usuarioLogado", usuario);
        model.addAttribute("podeOperar", admin || operador);
        model.addAttribute("administrador", admin);
    }
}
