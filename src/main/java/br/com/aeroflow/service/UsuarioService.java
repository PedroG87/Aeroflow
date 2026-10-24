package br.com.aeroflow.service;

import br.com.aeroflow.form.CadastroUsuario;
import br.com.aeroflow.model.*;
import br.com.aeroflow.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UsuarioService {
    public record ResumoUsuario(Long id, String nome, String email, Perfil perfil) { }
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    public boolean emailExiste(String email) { return usuarios.existsByEmailIgnoreCase(email); }

    @Transactional
    public Usuario cadastrar(CadastroUsuario cadastro) {
        // O cadastro público nunca recebe nem escolhe um perfil privilegiado.
        return usuarios.saveAndFlush(new Usuario(cadastro.getNome(), cadastro.getEmail(),
                encoder.encode(cadastro.getSenha()), Perfil.USUARIO));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<ResumoUsuario> listar() {
        return usuarios.findAllByOrderByNomeAsc().stream()
                .map(u -> new ResumoUsuario(u.getId(), u.getNome(), u.getEmail(), u.getPerfil())).toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void alterarPerfil(Long id, Perfil perfil, Long administradorId) {
        if (id.equals(administradorId)) {
            throw new IllegalArgumentException("Você não pode alterar o próprio perfil.");
        }
        var administradores = usuarios.bloquearPorPerfil(Perfil.ADMIN);
        var usuario = usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (usuario.getPerfil() == Perfil.ADMIN && perfil != Perfil.ADMIN && administradores.size() <= 1) {
            throw new IllegalArgumentException("O sistema precisa manter pelo menos um administrador.");
        }
        usuario.setPerfil(perfil);
    }
}
