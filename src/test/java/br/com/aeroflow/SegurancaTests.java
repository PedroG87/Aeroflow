package br.com.aeroflow;

import br.com.aeroflow.model.*;
import br.com.aeroflow.repository.*;
import br.com.aeroflow.security.UsuarioAutenticado;
import br.com.aeroflow.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SegurancaTests {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired AviaoRepository avioes;
    @Autowired FavoritoRepository favoritos;
    @Autowired PasswordEncoder encoder;
    @Autowired UsuarioService usuarioService;

    private Usuario criar(String email, Perfil perfil) {
        return usuarios.saveAndFlush(new Usuario("Conta de teste", email, encoder.encode("SenhaTeste123!"), perfil));
    }

    private Long aviaoId() { return avioes.findByMatriculaIgnoreCase("PR-AFL").orElseThrow().getId(); }

    @Test
    void visitantePodeExplorarSemLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("O mundo da aviação")))
                .andExpect(content().string(not(containsString("Painel operacional"))));
        mvc.perform(get("/avioes")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Nova aeronave"))));
        mvc.perform(get("/avioes/{id}", aviaoId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Entrar para favoritar")))
                .andExpect(content().string(not(containsString("Atualizar status operacional"))));
        mvc.perform(get("/voos")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/cadastro")).andExpect(status().isOk());
    }

    @Test
    void visitantePrecisaEntrarParaInteragir() throws Exception {
        for (String rota : new String[]{"/minha-conta", "/operacao", "/avioes/novo", "/admin/usuarios"}) {
            mvc.perform(get(rota)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }
        mvc.perform(post("/favoritos/{id}/adicionar", aviaoId()).with(csrf()))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void cadastroPublicoSempreCriaUsuarioComSenhaHashMesmoComPerfilForjado() throws Exception {
        mvc.perform(post("/cadastro").with(csrf())
                        .param("nome", "Maria Teste").param("email", " MARIA@EXEMPLO.COM ")
                        .param("senha", "MinhaSenha123!").param("confirmacaoSenha", "MinhaSenha123!")
                        .param("perfil", "ADMIN").param("id", "1"))
                .andExpect(redirectedUrl("/login?cadastrado"));
        var salvo = usuarios.findByEmailIgnoreCase("maria@exemplo.com").orElseThrow();
        assertThat(salvo.getPerfil()).isEqualTo(Perfil.USUARIO);
        assertThat(salvo.getSenhaHash()).isNotEqualTo("MinhaSenha123!");
        assertThat(encoder.matches("MinhaSenha123!", salvo.getSenhaHash())).isTrue();
    }

    @Test
    void cadastroRecusaEmailDuplicadoESenhasDiferentes() throws Exception {
        criar("duplicado@exemplo.com", Perfil.USUARIO);
        long antes = usuarios.count();
        mvc.perform(post("/cadastro").with(csrf()).param("nome", "Outro")
                        .param("email", "DUPLICADO@EXEMPLO.COM").param("senha", "MinhaSenha123!")
                        .param("confirmacaoSenha", "OutraSenha123!"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Já existe uma conta")))
                .andExpect(content().string(containsString("A confirmação deve ser igual")))
                .andExpect(content().string(not(containsString("MinhaSenha123!"))));
        assertThat(usuarios.count()).isEqualTo(antes);
    }

    @Test
    void loginValidaSenhaERedirecionaConformePerfil() throws Exception {
        for (Perfil perfil : Perfil.values()) {
            var conta = criar(perfil.name().toLowerCase() + "@login.com", perfil);
            MvcResult resultado = mvc.perform(post("/login").with(csrf())
                            .param("email", conta.getEmail()).param("password", "SenhaTeste123!"))
                    .andExpect(authenticated().withUsername(conta.getEmail()))
                    .andExpect(redirectedUrl("/entrar")).andReturn();
            var sessao = (MockHttpSession) resultado.getRequest().getSession(false);
            String destino = switch (perfil) {
                case USUARIO -> "/minha-conta";
                case OPERADOR -> "/operacao";
                case ADMIN -> "/admin/usuarios";
            };
            mvc.perform(get("/entrar").session(sessao)).andExpect(redirectedUrl(destino));
        }
    }

    @Test
    void senhaIncorretaNaoAutentica() throws Exception {
        criar("erro@login.com", Perfil.USUARIO);
        mvc.perform(post("/login").with(csrf()).param("email", "erro@login.com").param("password", "errada"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?erro"));
    }

    @Test
    void usuarioNaoPodeAcessarOperacaoNemForjarCadastroOuPerfil() throws Exception {
        var principal = new UsuarioAutenticado(criar("comum@teste.com", Perfil.USUARIO));
        mvc.perform(get("/operacao").with(user(principal))).andExpect(status().isForbidden());
        mvc.perform(get("/avioes/novo").with(user(principal))).andExpect(status().isForbidden());
        mvc.perform(post("/avioes").with(user(principal)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/avioes/{id}/status", aviaoId()).with(user(principal)).with(csrf())
                        .param("status", "Manutenção")).andExpect(status().isForbidden());
        mvc.perform(post("/admin/usuarios/{id}/perfil", principal.getId()).with(user(principal)).with(csrf())
                        .param("perfil", "ADMIN")).andExpect(status().isForbidden());
    }

    @Test
    void operadorPodeGerenciarFrotaMasNaoUsuarios() throws Exception {
        var principal = new UsuarioAutenticado(criar("operador@teste.com", Perfil.OPERADOR));
        mvc.perform(get("/operacao").with(user(principal))).andExpect(status().isOk());
        mvc.perform(get("/avioes/novo").with(user(principal))).andExpect(status().isOk());
        mvc.perform(get("/admin/usuarios").with(user(principal))).andExpect(status().isForbidden());
        mvc.perform(post("/avioes/{id}/status", aviaoId()).with(user(principal)).with(csrf())
                        .param("status", "Manutenção")).andExpect(redirectedUrl("/avioes/" + aviaoId()));
        assertThat(avioes.findById(aviaoId()).orElseThrow().getStatus()).isEqualTo("Manutenção");
    }

    @Test
    void somenteAdminPodePromoverOutrasContas() throws Exception {
        var admin = new UsuarioAutenticado(criar("admin@teste.com", Perfil.ADMIN));
        var comum = criar("promover@teste.com", Perfil.USUARIO);
        mvc.perform(get("/admin/usuarios").with(user(admin))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Usuários e perfis")));
        mvc.perform(post("/admin/usuarios/{id}/perfil", comum.getId()).with(user(admin)).with(csrf())
                        .param("perfil", "OPERADOR")).andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(usuarios.findById(comum.getId()).orElseThrow().getPerfil()).isEqualTo(Perfil.OPERADOR);
        mvc.perform(post("/admin/usuarios/{id}/perfil", admin.getId()).with(user(admin)).with(csrf())
                        .param("perfil", "USUARIO")).andExpect(flash().attribute("erro", "Você não pode alterar o próprio perfil."));
        assertThat(usuarios.findById(admin.getId()).orElseThrow().getPerfil()).isEqualTo(Perfil.ADMIN);
    }

    @Test
    void favoritosSaoPersistidosSemDuplicacaoEIsoladosPorUsuario() throws Exception {
        var maria = criar("maria@favoritos.com", Perfil.USUARIO);
        var joao = criar("joao@favoritos.com", Perfil.USUARIO);
        var pMaria = new UsuarioAutenticado(maria);
        var pJoao = new UsuarioAutenticado(joao);
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/favoritos/{id}/adicionar", aviaoId()).with(user(pMaria)).with(csrf())
                            .param("usuarioId", joao.getId().toString()))
                    .andExpect(redirectedUrl("/avioes/" + aviaoId()));
        }
        assertThat(favoritos.countByUsuarioId(maria.getId())).isEqualTo(1);
        assertThat(favoritos.countByUsuarioId(joao.getId())).isZero();
        mvc.perform(get("/minha-conta").with(user(pMaria))).andExpect(status().isOk())
                .andExpect(content().string(containsString("PR-AFL")));
        mvc.perform(get("/minha-conta").with(user(pJoao))).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("PR-AFL"))));
        mvc.perform(post("/favoritos/{id}/remover", aviaoId()).with(user(pJoao)).with(csrf()))
                .andExpect(redirectedUrl("/minha-conta"));
        assertThat(favoritos.countByUsuarioId(maria.getId())).isEqualTo(1);
        mvc.perform(post("/favoritos/{id}/remover", aviaoId()).with(user(pMaria)).with(csrf()))
                .andExpect(redirectedUrl("/minha-conta"));
        assertThat(favoritos.countByUsuarioId(maria.getId())).isZero();
    }

    @Test
    void postSemCsrfNaoPodeAlterarFavoritosOuCriarConta() throws Exception {
        var principal = new UsuarioAutenticado(criar("csrf@teste.com", Perfil.USUARIO));
        mvc.perform(post("/favoritos/{id}/adicionar", aviaoId()).with(user(principal)))
                .andExpect(status().isForbidden());
        assertThat(favoritos.countByUsuarioId(principal.getId())).isZero();
        mvc.perform(post("/cadastro")).andExpect(status().isForbidden());
    }

    @Test
    void rebaixamentoDePerfilValeMesmoComSessaoAntiga() throws Exception {
        var conta = criar("rebaixado@teste.com", Perfil.OPERADOR);
        var principalAntigo = new UsuarioAutenticado(conta);
        conta.setPerfil(Perfil.USUARIO);
        usuarios.saveAndFlush(conta);
        mvc.perform(get("/operacao").with(user(principalAntigo))).andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidaSessao() throws Exception {
        var conta = criar("sair@teste.com", Perfil.USUARIO);
        MvcResult login = mvc.perform(post("/login").with(csrf())
                        .param("email", conta.getEmail()).param("password", "SenhaTeste123!"))
                .andExpect(authenticated()).andReturn();
        var sessao = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(post("/logout").session(sessao).with(csrf()))
                .andExpect(redirectedUrl("/?saiu")).andExpect(unauthenticated());
        assertThat(sessao.isInvalid()).isTrue();
    }
}
