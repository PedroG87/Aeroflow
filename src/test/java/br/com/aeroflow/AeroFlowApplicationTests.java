package br.com.aeroflow;

import br.com.aeroflow.config.DadosIniciais;
import br.com.aeroflow.repository.AviaoRepository;
import br.com.aeroflow.repository.VooRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AeroFlowApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AviaoRepository avioes;

    @Autowired
    private VooRepository voos;

    @Autowired
    private DadosIniciais dadosIniciais;

    @Test
    void deveAbrirAsPaginasPrincipais() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Visão geral")));
        mockMvc.perform(get("/avioes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A320neo")));
        mockMvc.perform(get("/avioes/novo").with(user("operador").roles("OPERADOR")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Informações de cadastro")));
        Long aviaoId = avioes.findByMatriculaIgnoreCase("PR-AFL").orElseThrow().getId();
        mockMvc.perform(get("/avioes/{id}", aviaoId))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PR-AFL")));
        mockMvc.perform(get("/voos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AF 2041")));
    }

    @Test
    void deveCadastrarUmaAeronaveNoBancoEExibirNaLista() throws Exception {
        mockMvc.perform(post("/avioes").with(user("operador").roles("OPERADOR")).with(csrf())
                        .param("matricula", "PR-TST")
                        .param("modelo", "Phenom 300E")
                        .param("fabricante", "Embraer")
                        .param("capacidade", "10")
                        .param("autonomia", "3724")
                        .param("status", "Disponível")
                        .param("proximaManutencao", "12/12/2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/avioes"));

        var salvo = avioes.findByMatriculaIgnoreCase("PR-TST").orElseThrow();
        assertThat(salvo.getId()).isPositive();
        assertThat(salvo.getCapacidade()).isEqualTo(10);

        mockMvc.perform(get("/avioes"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Phenom 300E")))
                .andExpect(content().string(containsString("PR-TST")));
    }

    @Test
    void deveRecusarMatriculaDuplicadaSemAlterarOBanco() throws Exception {
        long quantidadeAntes = avioes.count();
        mockMvc.perform(post("/avioes").with(user("operador").roles("OPERADOR")).with(csrf())
                        .param("matricula", " pr-afl ")
                        .param("modelo", "Duplicado")
                        .param("fabricante", "Airbus")
                        .param("capacidade", "100")
                        .param("autonomia", "3000")
                        .param("status", "Disponível")
                        .param("proximaManutencao", "12/12/2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Já existe uma aeronave com esta matrícula.")));
        assertThat(avioes.count()).isEqualTo(quantidadeAntes);
    }

    @Test
    void deveValidarCamposNoBackend() throws Exception {
        long quantidadeAntes = avioes.count();
        mockMvc.perform(post("/avioes").with(user("operador").roles("OPERADOR")).with(csrf())
                        .param("matricula", "PR-INV")
                        .param("modelo", "")
                        .param("fabricante", "Embraer")
                        .param("capacidade", "-1")
                        .param("autonomia", "0")
                        .param("status", "Inválido")
                        .param("proximaManutencao", "data inválida"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Revise os dados do cadastro")));
        assertThat(avioes.count()).isEqualTo(quantidadeAntes);
    }

    @Test
    void deveRetornar404ParaAeronaveInexistente() throws Exception {
        mockMvc.perform(get("/avioes/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveManterExemplosSemDuplicarAoInicializarNovamente() {
        long quantidadeAvioes = avioes.count();
        long quantidadeVoos = voos.count();
        dadosIniciais.run();
        assertThat(avioes.count()).isEqualTo(quantidadeAvioes);
        assertThat(voos.count()).isEqualTo(quantidadeVoos);
        assertThat(voos.findAllByOrderByHorarioAsc())
                .allSatisfy(voo -> assertThat(voo.getAviao().getId()).isNotNull());
    }
}
