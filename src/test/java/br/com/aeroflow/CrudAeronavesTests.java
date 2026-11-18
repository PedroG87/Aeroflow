package br.com.aeroflow;

import br.com.aeroflow.model.*;
import br.com.aeroflow.repository.*;
import br.com.aeroflow.config.DadosIniciais;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CrudAeronavesTests {
    @Autowired MockMvc mvc;
    @Autowired AviaoRepository avioes;
    @Autowired VooRepository voos;
    @Autowired UsuarioRepository usuarios;
    @Autowired FavoritoRepository favoritos;
    @Autowired DadosIniciais dadosIniciais;

    private Aviao criar() {
        return avioes.saveAndFlush(new Aviao(null, "PR-CRUD", "Modelo original", "Embraer",
                10, 3000, "Disponível", "12/12/2026"));
    }

    private MockHttpServletRequestBuilder edicao(Long id, String matricula) {
        return post("/avioes/{id}/editar", id).with(user("operador").roles("OPERADOR")).with(csrf())
                .param("matricula", matricula).param("modelo", "Modelo atualizado").param("fabricante", "Airbus")
                .param("capacidade", "150").param("autonomia", "5000").param("status", "Manutenção")
                .param("proximaManutencao", "20/12/2026");
    }

    @Test
    void operadorRecebeFormularioPreenchido() throws Exception {
        var aviao = criar();
        mvc.perform(get("/avioes/{id}/editar", aviao.getId()).with(user("operador").roles("OPERADOR")))
                .andExpect(status().isOk()).andExpect(view().name("avioes/cadastro"))
                .andExpect(model().attribute("edicao", true))
                .andExpect(content().string(containsString("Modelo original")))
                .andExpect(content().string(containsString("/avioes/" + aviao.getId() + "/editar")));
    }

    @Test
    void editaTodosOsCamposSemCriarRegistroOuAceitarIdDoFormulario() throws Exception {
        var aviao = criar();
        var outro = avioes.findByMatriculaIgnoreCase("PR-AFL").orElseThrow();
        long antes = avioes.count();
        mvc.perform(edicao(aviao.getId(), " pr-edit ").param("id", outro.getId().toString()))
                .andExpect(redirectedUrl("/avioes/" + aviao.getId()));
        var salvo = avioes.findById(aviao.getId()).orElseThrow();
        assertThat(avioes.count()).isEqualTo(antes);
        assertThat(salvo.getMatricula()).isEqualTo("PR-EDIT");
        assertThat(salvo.getModelo()).isEqualTo("Modelo atualizado");
        assertThat(salvo.getFabricante()).isEqualTo("Airbus");
        assertThat(salvo.getCapacidade()).isEqualTo(150);
        assertThat(salvo.getAutonomia()).isEqualTo(5000);
        assertThat(salvo.getStatus()).isEqualTo("Manutenção");
        assertThat(salvo.getProximaManutencao()).isEqualTo("20/12/2026");
        assertThat(outro.getMatricula()).isEqualTo("PR-AFL");
    }

    @Test
    void permiteManterAMatriculaDaPropriaAeronave() throws Exception {
        var aviao = criar();
        mvc.perform(edicao(aviao.getId(), "PR-CRUD")).andExpect(redirectedUrl("/avioes/" + aviao.getId()));
    }

    @Test
    void recusaMatriculaDeOutraAeronaveSemAlterarDados() throws Exception {
        var aviao = criar();
        mvc.perform(edicao(aviao.getId(), "pr-afl"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("aviao", "matricula"))
                .andExpect(content().string(containsString("Já existe uma aeronave com esta matrícula.")));
        assertThat(avioes.findById(aviao.getId()).orElseThrow().getModelo()).isEqualTo("Modelo original");
    }

    @Test
    void validacaoDaEdicaoMantemFormularioERegistroOriginal() throws Exception {
        var aviao = criar();
        mvc.perform(edicao(aviao.getId(), "PR-CRUD").with(requisicao -> {
                    requisicao.setParameter("modelo", "");
                    requisicao.setParameter("capacidade", "-2");
                    return requisicao;
                }))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("aviao", "modelo", "capacidade"))
                .andExpect(content().string(containsString("Salvar alterações")))
                .andExpect(content().string(containsString("/avioes/" + aviao.getId() + "/editar")));
        assertThat(avioes.findById(aviao.getId()).orElseThrow().getCapacidade()).isEqualTo(10);
    }

    @Test
    void alteracaoDaMatriculaPreservaRelacionamentoComVoos() throws Exception {
        var aviao = avioes.findByMatriculaIgnoreCase("PR-AFL").orElseThrow();
        mvc.perform(edicao(aviao.getId(), "PR-NOVA")).andExpect(redirectedUrl("/avioes/" + aviao.getId()));
        assertThat(voos.findAllByOrderByHorarioAsc().stream()
                .filter(voo -> voo.getAviao().getId().equals(aviao.getId())))
                .isNotEmpty().allSatisfy(voo -> assertThat(voo.getAeronave()).isEqualTo("PR-NOVA"));
        long quantidade = avioes.count();
        dadosIniciais.run();
        assertThat(avioes.count()).isEqualTo(quantidade);
        assertThat(avioes.existsByMatriculaIgnoreCase("PR-AFL")).isFalse();
    }

    @Test
    void confirmacaoNaoExcluiAntesDoPost() throws Exception {
        var aviao = criar();
        mvc.perform(get("/avioes/{id}/excluir", aviao.getId()).with(user("operador").roles("OPERADOR")))
                .andExpect(status().isOk()).andExpect(view().name("avioes/excluir"))
                .andExpect(content().string(containsString("Confirmar exclusão")));
        assertThat(avioes.existsById(aviao.getId())).isTrue();
    }

    @Test
    void excluiAeronaveSemVinculos() throws Exception {
        var aviao = criar();
        mvc.perform(post("/avioes/{id}/excluir", aviao.getId()).with(user("operador").roles("OPERADOR")).with(csrf()))
                .andExpect(redirectedUrl("/avioes")).andExpect(flash().attributeExists("mensagem"));
        assertThat(avioes.existsById(aviao.getId())).isFalse();
    }

    @Test
    void bloqueiaExclusaoDeAeronaveComVoo() throws Exception {
        var aviao = criar();
        var voo = voos.saveAndFlush(new Voo("AF-CRUD", "Recife", "Maceió", "10:00", aviao, "Previsto"));
        mvc.perform(post("/avioes/{id}/excluir", aviao.getId()).with(user("operador").roles("OPERADOR")).with(csrf()))
                .andExpect(redirectedUrl("/avioes/" + aviao.getId()))
                .andExpect(flash().attribute("erro", containsString("voos")));
        assertThat(avioes.existsById(aviao.getId())).isTrue();
        assertThat(voos.existsById(voo.getId())).isTrue();
    }

    @Test
    void bloqueiaExclusaoDeAeronaveFavoritada() throws Exception {
        var aviao = criar();
        var usuario = usuarios.saveAndFlush(new Usuario("Teste", "crud@example.test", "hash-apenas-de-teste", Perfil.USUARIO));
        var favorito = favoritos.saveAndFlush(new Favorito(usuario, aviao));
        mvc.perform(post("/avioes/{id}/excluir", aviao.getId()).with(user("operador").roles("OPERADOR")).with(csrf()))
                .andExpect(redirectedUrl("/avioes/" + aviao.getId()))
                .andExpect(flash().attribute("erro", containsString("favoritos")));
        assertThat(avioes.existsById(aviao.getId())).isTrue();
        assertThat(favoritos.existsById(favorito.getId())).isTrue();
    }

    @Test
    void rotasNovasRetornam404ParaIdInexistente() throws Exception {
        for (String acao : new String[] {"editar", "excluir"}) {
            mvc.perform(get("/avioes/999999/" + acao).with(user("operador").roles("OPERADOR")))
                    .andExpect(status().isNotFound());
            mvc.perform(post("/avioes/999999/" + acao).with(user("operador").roles("OPERADOR")).with(csrf()))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void visitanteEUsuarioComumNaoPodemEditarNemExcluir() throws Exception {
        var aviao = criar();
        for (String acao : new String[] {"editar", "excluir"}) {
            String rota = "/avioes/" + aviao.getId() + "/" + acao;
            mvc.perform(get(rota)).andExpect(redirectedUrl("/login"));
            mvc.perform(post(rota).with(csrf())).andExpect(redirectedUrl("/login"));
            mvc.perform(get(rota).with(user("comum").roles("USUARIO"))).andExpect(status().isForbidden());
            mvc.perform(post(rota).with(user("comum").roles("USUARIO")).with(csrf())).andExpect(status().isForbidden());
        }
        assertThat(avioes.existsById(aviao.getId())).isTrue();
    }

    @Test
    void alteracoesExigemCsrf() throws Exception {
        var aviao = criar();
        for (String acao : new String[] {"editar", "excluir"}) {
            mvc.perform(post("/avioes/{id}/" + acao, aviao.getId()).with(user("operador").roles("OPERADOR")))
                    .andExpect(status().isForbidden());
        }
        assertThat(avioes.existsById(aviao.getId())).isTrue();
    }

    @Test
    void administradorTambemPodeEditarEExcluir() throws Exception {
        var aviao = criar();
        mvc.perform(edicao(aviao.getId(), "PR-ADMIN").with(user("administrador").roles("ADMIN")))
                .andExpect(redirectedUrl("/avioes/" + aviao.getId()));
        mvc.perform(post("/avioes/{id}/excluir", aviao.getId()).with(user("administrador").roles("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/avioes"));
        assertThat(avioes.existsById(aviao.getId())).isFalse();
    }
}
