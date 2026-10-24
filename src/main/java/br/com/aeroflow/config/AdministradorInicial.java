package br.com.aeroflow.config;

import br.com.aeroflow.form.CadastroUsuario;
import br.com.aeroflow.model.*;
import br.com.aeroflow.repository.UsuarioRepository;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdministradorInicial implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final Validator validator;
    private final String email;
    private final String senha;

    public AdministradorInicial(UsuarioRepository usuarios, PasswordEncoder encoder, Validator validator,
            @Value("${aeroflow.admin.email:admin@aeroflow.local}") String email,
            @Value("${aeroflow.admin.senha:}") String senha) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.validator = validator;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (senha.isBlank() || usuarios.existsByPerfil(Perfil.ADMIN)) return;
        var cadastro = new CadastroUsuario();
        cadastro.setNome("Administrador");
        cadastro.setEmail(email);
        cadastro.setSenha(senha);
        cadastro.setConfirmacaoSenha(senha);
        if (!validator.validate(cadastro).isEmpty()) {
            throw new IllegalStateException("Confira AEROFLOW_ADMIN_EMAIL e AEROFLOW_ADMIN_SENHA (8 a 64 caracteres).");
        }
        if (usuarios.existsByEmailIgnoreCase(cadastro.getEmail())) {
            throw new IllegalStateException("O e-mail do administrador inicial já está cadastrado; configure outro e-mail.");
        }
        usuarios.save(new Usuario("Administrador", cadastro.getEmail(), encoder.encode(senha), Perfil.ADMIN));
    }
}
