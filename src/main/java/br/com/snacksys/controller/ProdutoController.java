package br.com.snacksys.controller;

import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.produto.CategoriaService;
import br.com.snacksys.produto.ProdutoForm;
import br.com.snacksys.produto.ProdutoService;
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
@RequestMapping("/gestao/produtos")
public class ProdutoController {

    private static final String REDIRECT = "redirect:/gestao/produtos";
    private static final String FORMULARIO = "gestao/produto-form";

    private final ProdutoService produtoService;
    private final CategoriaService categoriaService;

    public ProdutoController(ProdutoService produtoService, CategoriaService categoriaService) {
        this.produtoService = produtoService;
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String busca, Model model) {
        model.addAttribute("busca", busca);
        model.addAttribute("produtos", produtoService.listar(busca));
        return "gestao/produtos";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        return formulario(model.addAttribute("form", ProdutoForm.vazio()), null);
    }

    @GetMapping("/{id}")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes atributos) {
        try {
            return formulario(model.addAttribute("form", ProdutoForm.de(produtoService.buscar(id))), id);
        } catch (RegraNegocioException e) {
            atributos.addFlashAttribute(Mensagens.ERRO, e.getMessage());
            return REDIRECT;
        }
    }

    @PostMapping
    public String criar(@Valid @ModelAttribute("form") ProdutoForm form, BindingResult resultado,
                        Model model, RedirectAttributes atributos) {
        if (resultado.hasErrors()) {
            return formulario(model, null);
        }
        Mensagens.executar(atributos, "Produto cadastrado.", () -> produtoService.criar(form));
        return REDIRECT;
    }

    @PostMapping("/{id}")
    public String atualizar(@PathVariable Long id, @Valid @ModelAttribute("form") ProdutoForm form,
                            BindingResult resultado, Model model, RedirectAttributes atributos) {
        if (resultado.hasErrors()) {
            return formulario(model, id);
        }
        Mensagens.executar(atributos, "Produto atualizado.", () -> produtoService.atualizar(id, form));
        return REDIRECT;
    }

    @PostMapping("/{id}/ativo")
    public String alternarAtivo(@PathVariable Long id, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Produto atualizado.", () -> produtoService.alternarAtivo(id));
        return REDIRECT;
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Produto excluído.", () -> produtoService.excluir(id));
        return REDIRECT;
    }

    // Com erro, o "form" já está no modelo junto com as mensagens; recolocá-lo as descartaria
    private String formulario(Model model, Long id) {
        model.addAttribute("produtoId", id);
        model.addAttribute("categorias", categoriaService.listar());
        return FORMULARIO;
    }
}
