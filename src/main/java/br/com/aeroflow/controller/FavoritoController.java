package br.com.aeroflow.controller;

import br.com.aeroflow.security.UsuarioAutenticado;
import br.com.aeroflow.service.FavoritoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/favoritos")
public class FavoritoController {
    private final FavoritoService favoritos;
    public FavoritoController(FavoritoService favoritos) { this.favoritos = favoritos; }

    @PostMapping("/{aviaoId}/adicionar")
    public String adicionar(@PathVariable Long aviaoId, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        favoritos.adicionar(usuario.getId(), aviaoId);
        return "redirect:/avioes/" + aviaoId;
    }

    @PostMapping("/{aviaoId}/remover")
    public String remover(@PathVariable Long aviaoId, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        favoritos.remover(usuario.getId(), aviaoId);
        return "redirect:/minha-conta";
    }
}
