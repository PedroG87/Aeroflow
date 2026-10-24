package br.com.aeroflow.form;

import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class CadastroUsuario {
    @NotBlank(message = "Informe seu nome.")
    @Size(max = 100, message = "O nome deve ter até 100 caracteres.")
    private String nome;

    @NotBlank(message = "Informe seu e-mail.")
    @Email(message = "Informe um e-mail válido.")
    @Size(max = 254, message = "O e-mail é muito longo.")
    private String email;

    @NotBlank(message = "Informe uma senha.")
    @Size(min = 8, max = 64, message = "A senha deve ter de 8 a 64 caracteres.")
    private String senha;

    @NotBlank(message = "Confirme sua senha.")
    private String confirmacaoSenha;

    @AssertTrue(message = "A confirmação deve ser igual à senha.")
    public boolean isConfirmacaoValida() {
        return senha == null || senha.equals(confirmacaoSenha);
    }

    @AssertTrue(message = "A senha deve ocupar no máximo 72 bytes; use menos caracteres especiais.")
    public boolean isTamanhoSenhaValido() {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome == null ? null : nome.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT); }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
    public String getConfirmacaoSenha() { return confirmacaoSenha; }
    public void setConfirmacaoSenha(String confirmacaoSenha) { this.confirmacaoSenha = confirmacaoSenha; }
}
