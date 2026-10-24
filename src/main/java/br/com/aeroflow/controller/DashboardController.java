package br.com.aeroflow.controller;

import br.com.aeroflow.service.FrotaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final FrotaService frotaService;

    public DashboardController(FrotaService frotaService) {
        this.frotaService = frotaService;
    }

    @GetMapping("/")
    public String publico(Model model) {
        model.addAttribute("avioes", frotaService.listar());
        model.addAttribute("voos", frotaService.listarVoos().stream().limit(3).toList());
        return "publico";
    }

    @GetMapping("/operacao")
    public String dashboard(Model model) {
        model.addAttribute("totalAvioes", frotaService.listar().size());
        model.addAttribute("disponiveis", frotaService.contarPorStatus("Disponível"));
        model.addAttribute("emVoo", frotaService.contarPorStatus("Em voo"));
        model.addAttribute("emManutencao", frotaService.contarPorStatus("Manutenção"));
        model.addAttribute("avioes", frotaService.listar());
        model.addAttribute("voos", frotaService.listarVoos().stream().limit(3).toList());
        return "index";
    }
}
