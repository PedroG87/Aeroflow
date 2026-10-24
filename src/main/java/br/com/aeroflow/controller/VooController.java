package br.com.aeroflow.controller;

import br.com.aeroflow.service.FrotaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class VooController {
    private final FrotaService frotaService;

    public VooController(FrotaService frotaService) {
        this.frotaService = frotaService;
    }

    @GetMapping("/voos")
    public String voos(Model model) {
        model.addAttribute("voos", frotaService.listarVoos());
        return "voos";
    }
}
