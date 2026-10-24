package br.com.aeroflow.security;

import br.com.aeroflow.repository.UsuarioRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class AtualizarPerfilFilter extends OncePerRequestFilter {
    private final UsuarioRepository usuarios;
    public AtualizarPerfilFilter(UsuarioRepository usuarios) { this.usuarios = usuarios; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof UsuarioAutenticado atual) {
            var registro = usuarios.findById(atual.getId());
            if (registro.isEmpty()) {
                SecurityContextHolder.clearContext();
                HttpSession sessao = request.getSession(false);
                if (sessao != null) sessao.invalidate();
            } else {
                // Mudanças feitas pelo administrador valem também nas sessões já abertas.
                var principal = new UsuarioAutenticado(registro.get());
                var nova = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                nova.setDetails(autenticacao.getDetails());
                SecurityContextHolder.getContext().setAuthentication(nova);
            }
        }
        chain.doFilter(request, response);
    }
}
