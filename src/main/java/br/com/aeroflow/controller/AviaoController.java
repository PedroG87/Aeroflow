package br.com.aeroflow.controller;

import br.com.aeroflow.model.Aviao;
import br.com.aeroflow.exception.RegraDeNegocioException;
import br.com.aeroflow.service.FrotaService;
import br.com.aeroflow.service.FavoritoService;
import br.com.aeroflow.security.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/avioes")
public class AviaoController {
    private final FrotaService frotaService;
    private final FavoritoService favoritos;

    public AviaoController(FrotaService frotaService, FavoritoService favoritos) {
        this.frotaService = frotaService;
        this.favoritos = favoritos;
    }

    @InitBinder("aviao")
    public void configurarCamposDoCadastro(WebDataBinder binder) {
        binder.setAllowedFields("matricula", "modelo", "fabricante", "capacidade", "autonomia", "status", "proximaManutencao");
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("avioes", frotaService.listar());
        return "avioes/listagem";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        model.addAttribute("aviao", new Aviao());
        return "avioes/cadastro";
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute Aviao aviao, BindingResult resultado,
                            RedirectAttributes redirectAttributes) {
        if (!resultado.hasFieldErrors("matricula") && frotaService.matriculaExiste(aviao.getMatricula())) {
            resultado.rejectValue("matricula", "duplicada", "Já existe uma aeronave com esta matrícula.");
        }
        if (resultado.hasErrors()) {
            return "avioes/cadastro";
        }
        try {
            frotaService.cadastrar(aviao);
        } catch (RegraDeNegocioException erro) {
            resultado.rejectValue("matricula", "duplicada", erro.getMessage());
            return "avioes/cadastro";
        } catch (DataIntegrityViolationException erro) {
            resultado.reject("integridade", "Não foi possível salvar. Confira os dados e se a matrícula já está cadastrada.");
            return "avioes/cadastro";
        }
        redirectAttributes.addFlashAttribute("mensagem", "Aeronave cadastrada com sucesso!");
        return "redirect:/avioes";
    }

    @GetMapping("/{id}")
    public String detalhes(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        Aviao aviao = frotaService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aeronave não encontrada"));
        model.addAttribute("aviao", aviao);
        model.addAttribute("favoritado", usuario != null && favoritos.contem(usuario.getId(), id));
        return "avioes/detalhes";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("aviao", buscarOu404(id));
        model.addAttribute("edicao", true);
        return "avioes/cadastro";
    }

    @PostMapping("/{id}/editar")
    public String salvarEdicao(@PathVariable Long id, @Valid @ModelAttribute Aviao aviao,
                              BindingResult resultado, Model model, RedirectAttributes redirect) {
        buscarOu404(id);
        aviao.setId(id);
        model.addAttribute("edicao", true);
        if (resultado.hasErrors()) return "avioes/cadastro";
        try {
            frotaService.editar(id, aviao);
        } catch (RegraDeNegocioException erro) {
            resultado.rejectValue("matricula", "duplicada", erro.getMessage());
            return "avioes/cadastro";
        } catch (DataIntegrityViolationException erro) {
            resultado.reject("integridade", "Não foi possível salvar. Confira os dados e se a matrícula já está cadastrada.");
            return "avioes/cadastro";
        }
        redirect.addFlashAttribute("mensagem", "Aeronave atualizada com sucesso!");
        return "redirect:/avioes/" + id;
    }

    @GetMapping("/{id}/excluir")
    public String confirmarExclusao(@PathVariable Long id, Model model) {
        model.addAttribute("aviao", buscarOu404(id));
        model.addAttribute("impedimento", frotaService.impedimentoExclusao(id));
        return "avioes/excluir";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            frotaService.excluir(id);
        } catch (RegraDeNegocioException erro) {
            redirect.addFlashAttribute("erro", erro.getMessage());
            return "redirect:/avioes/" + id;
        } catch (DataIntegrityViolationException erro) {
            redirect.addFlashAttribute("erro", "Não foi possível excluir: a aeronave recebeu um vínculo. Confira os voos e favoritos.");
            return "redirect:/avioes/" + id;
        }
        redirect.addFlashAttribute("mensagem", "Aeronave excluída com sucesso!");
        return "redirect:/avioes";
    }

    private Aviao buscarOu404(Long id) {
        return frotaService.buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aeronave não encontrada"));
    }

    @PostMapping("/{id}/status")
    public String atualizarStatus(@PathVariable Long id, @RequestParam String status,
                                  RedirectAttributes redirect) {
        frotaService.atualizarStatus(id, status);
        redirect.addFlashAttribute("mensagem", "Status da aeronave atualizado.");
        return "redirect:/avioes/" + id;
    }
}
