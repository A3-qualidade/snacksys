package br.com.snacksys.controller;

import br.com.snacksys.funcionario.FuncionarioAutenticado;
import br.com.snacksys.funcionario.FuncionarioForm;
import br.com.snacksys.funcionario.FuncionarioService;
import br.com.snacksys.funcionario.Perfil;
import br.com.snacksys.pedido.RegraNegocioException;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestao/funcionarios")
public class FuncionarioController {

    private static final String REDIRECT = "redirect:/gestao/funcionarios";

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("funcionarios", funcionarioService.listar());
        return "gestao/funcionarios";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        return formulario(model.addAttribute("form", FuncionarioForm.vazio()), null);
    }

    @GetMapping("/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes atributos) {
        try {
            return formulario(model.addAttribute("form", FuncionarioForm.de(funcionarioService.buscar(id))), id);
        } catch (RegraNegocioException e) {
            atributos.addFlashAttribute(Mensagens.ERRO, e.getMessage());
            return REDIRECT;
        }
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") FuncionarioForm form, BindingResult resultado,
                        Model model, RedirectAttributes atributos) {
        if (resultado.hasErrors()) {
            return formulario(model, null);
        }
        try {
            funcionarioService.criar(form);
        } catch (RegraNegocioException e) {
            return formularioComErro(model, null, e);
        }
        atributos.addFlashAttribute(Mensagens.SUCESSO, "Funcionário cadastrado.");
        return REDIRECT;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") FuncionarioForm form,
                            BindingResult resultado, Model model, RedirectAttributes atributos,
                            @AuthenticationPrincipal FuncionarioAutenticado logado) {
        if (resultado.hasErrors()) {
            return formulario(model, id);
        }
        try {
            funcionarioService.atualizar(id, form, logado.getId());
        } catch (RegraNegocioException e) {
            return formularioComErro(model, id, e);
        }
        atributos.addFlashAttribute(Mensagens.SUCESSO, "Funcionário atualizado.");
        return REDIRECT;
    }

    @PostMapping("/{id}/ativo")
    public String alternarAtivo(@PathVariable Long id, RedirectAttributes atributos,
                                @AuthenticationPrincipal FuncionarioAutenticado logado) {
        Mensagens.executar(atributos, "Funcionário atualizado.",
                () -> funcionarioService.alternarAtivo(id, logado.getId()));
        return REDIRECT;
    }

    private String formularioComErro(Model model, Long id, RegraNegocioException erro) {
        model.addAttribute(Mensagens.ERRO, erro.getMessage());
        return formulario(model, id);
    }

    // Com erro, o "form" já está no modelo junto com as mensagens; recolocá-lo as descartaria
    private String formulario(Model model, Long id) {
        model.addAttribute("funcionarioId", id);
        model.addAttribute("perfis", Perfil.values());
        return "gestao/funcionario-form";
    }
}
