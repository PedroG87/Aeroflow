package br.com.aeroflow.config;

import br.com.aeroflow.model.Aviao;
import br.com.aeroflow.model.Voo;
import br.com.aeroflow.repository.AviaoRepository;
import br.com.aeroflow.repository.VooRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "aeroflow.dados-exemplo", havingValue = "true", matchIfMissing = true)
public class DadosIniciais implements CommandLineRunner {
    private final AviaoRepository avioes;
    private final VooRepository voos;

    public DadosIniciais(AviaoRepository avioes, VooRepository voos) {
        this.avioes = avioes;
        this.voos = voos;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // Nao recria exemplos que o operador ja editou ou removeu.
        if (avioes.count() > 0 || voos.count() > 0) return;
        Aviao airbus = cadastrarSeAusente(new Aviao(null, "PR-AFL", "A320neo", "Airbus", 186, 6300, "Disponível", "22/10/2026"));
        Aviao boeing = cadastrarSeAusente(new Aviao(null, "PR-SKY", "737 MAX 8", "Boeing", 178, 6570, "Em voo", "05/11/2026"));
        Aviao embraer = cadastrarSeAusente(new Aviao(null, "PS-JET", "E195-E2", "Embraer", 146, 4815, "Manutenção", "18/09/2026"));

        cadastrarSeAusente(new Voo("AF 2041", "São Paulo", "Recife", "08:40", boeing, "Embarcando"));
        cadastrarSeAusente(new Voo("AF 1730", "Brasília", "Salvador", "10:15", airbus, "No horário"));
        cadastrarSeAusente(new Voo("AF 3902", "Recife", "Fortaleza", "12:05", embraer, "Reprogramado"));
        cadastrarSeAusente(new Voo("AF 1188", "São Paulo", "Florianópolis", "14:30", airbus, "Previsto"));
    }

    private Aviao cadastrarSeAusente(Aviao aviao) {
        return avioes.findByMatriculaIgnoreCase(aviao.getMatricula())
                .orElseGet(() -> avioes.save(aviao));
    }

    private void cadastrarSeAusente(Voo voo) {
        if (!voos.existsByCodigo(voo.getCodigo())) {
            voos.save(voo);
        }
    }
}
