package br.com.snacksys.controller;

import br.com.snacksys.produto.CategoriaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestao/categorias")
public class CategoriaController {

    private static final String REDIRECT = "redirect:/gestao/categorias";

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categorias", categoriaService.listar());
        return "gestao/categorias";
    }

    @PostMapping
    public String criar(@RequestParam String nome, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Categoria criada.", () -> categoriaService.criar(nome));
        return REDIRECT;
    }

    @PostMapping("/{id}")
    public String renomear(@PathVariable Long id, @RequestParam String nome, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Categoria atualizada.", () -> categoriaService.renomear(id, nome));
        return REDIRECT;
    }

    @PostMapping("/{id}/ativa")
    public String alternarAtiva(@PathVariable Long id, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Categoria atualizada.", () -> categoriaService.alternarAtiva(id));
        return REDIRECT;
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Categoria excluída.", () -> categoriaService.excluir(id));
        return REDIRECT;
    }
}
