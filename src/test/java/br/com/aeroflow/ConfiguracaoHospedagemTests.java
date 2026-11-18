package br.com.aeroflow;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.ResourcePropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class ConfiguracaoHospedagemTests {
    private MockEnvironment ambienteLocal() throws IOException {
        var ambiente = new MockEnvironment();
        ambiente.getPropertySources().addLast(new ResourcePropertySource("classpath:application.properties"));
        return ambiente;
    }

    @Test
    void mantemPortaPadraoSemVariavelDoRender() throws IOException {
        assertThat(ambienteLocal().getProperty("server.port", Integer.class)).isEqualTo(8080);
    }

    @Test
    void respeitaPortaFornecidaPelaHospedagem() throws IOException {
        var ambiente = ambienteLocal().withProperty("PORT", "10000");
        assertThat(ambiente.getProperty("server.port", Integer.class)).isEqualTo(10000);
    }

    @Test
    void perfilRenderProtegeSessaoSemTrocarConfiguracaoDoBanco() throws IOException {
        var local = ambienteLocal();
        var render = ambienteLocal();
        render.getPropertySources().addFirst(new ResourcePropertySource("classpath:application-render.properties"));

        assertThat(render.getProperty("server.address")).isEqualTo("0.0.0.0");
        assertThat(render.getProperty("server.forward-headers-strategy")).isEqualTo("framework");
        assertThat(render.getProperty("server.servlet.session.cookie.secure", Boolean.class)).isTrue();
        assertThat(render.getProperty("spring.thymeleaf.cache", Boolean.class)).isTrue();
        for (String propriedade : new String[] {
                "spring.datasource.url", "spring.datasource.username", "spring.datasource.password"}) {
            assertThat(render.getProperty(propriedade)).isEqualTo(local.getProperty(propriedade));
        }
    }
}
