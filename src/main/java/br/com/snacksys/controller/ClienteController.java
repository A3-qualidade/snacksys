package br.com.snacksys.controller;

import br.com.snacksys.cliente.ClienteForm;
import br.com.snacksys.cliente.ClienteService;
import br.com.snacksys.pedido.RegraNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestao/clientes")
public class ClienteController {

    private static final String REDIRECT = "redirect:/gestao/clientes";

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String busca, Model model) {
        model.addAttribute("busca", busca);
        model.addAttribute("clientes", clienteService.listar(busca));
        return "gestao/clientes";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        return formulario(model, new ClienteForm(), null);
    }

    @GetMapping("/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes atributos) {
        try {
            return formulario(model, ClienteForm.de(clienteService.buscar(id)), id);
        } catch (RegraNegocioException e) {
            atributos.addFlashAttribute(Mensagens.ERRO, e.getMessage());
            return REDIRECT;
        }
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") ClienteForm form, BindingResult resultado,
                        Model model, RedirectAttributes atributos) {
        return salvar(form, resultado, model, atributos, null);
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") ClienteForm form,
                            BindingResult resultado, Model model, RedirectAttributes atributos) {
        return salvar(form, resultado, model, atributos, id);
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Cliente excluído.", () -> clienteService.excluir(id));
        return REDIRECT;
    }

    private String salvar(ClienteForm form, BindingResult resultado, Model model,
                          RedirectAttributes atributos, Long id) {
        if (resultado.hasErrors()) {
            return formulario(model, form, id);
        }
        try {
            if (id == null) {
                clienteService.criar(form);
            } else {
                clienteService.atualizar(id, form);
            }
        } catch (RegraNegocioException e) {
            model.addAttribute(Mensagens.ERRO, e.getMessage());
            return formulario(model, form, id);
        }
        atributos.addFlashAttribute(Mensagens.SUCESSO, "Cliente salvo.");
        return REDIRECT;
    }

    private String formulario(Model model, ClienteForm form, Long id) {
        model.addAttribute("form", form);
        model.addAttribute("clienteId", id);
        return "gestao/cliente-form";
    }
}
