package br.com.snacksys.controller;

import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.funcionario.FuncionarioAutenticado;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.produto.ProdutoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestao/estoque")
public class EstoqueController {

    private static final String REDIRECT = "redirect:/gestao/estoque";

    private final EstoqueService estoqueService;
    private final ProdutoService produtoService;

    public EstoqueController(EstoqueService estoqueService, ProdutoService produtoService) {
        this.estoqueService = estoqueService;
        this.produtoService = produtoService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("itens", estoqueService.listarSaldos());
        return "gestao/estoque";
    }

    @GetMapping("/{produtoId}")
    public String detalhar(@PathVariable Long produtoId, Model model, RedirectAttributes atributos) {
        try {
            model.addAttribute("produto", produtoService.buscar(produtoId));
            model.addAttribute("saldo", estoqueService.consultarSaldo(produtoId));
            model.addAttribute("movimentacoes", estoqueService.consultarHistorico(produtoId));
            return "gestao/estoque-produto";
        } catch (RegraNegocioException | IllegalStateException e) {
            atributos.addFlashAttribute(Mensagens.ERRO, e.getMessage());
            return REDIRECT;
        }
    }

    @PostMapping("/{produtoId}/entrada")
    public String entrada(@PathVariable Long produtoId, @RequestParam int quantidade,
                          @RequestParam(required = false) String motivo,
                          @AuthenticationPrincipal FuncionarioAutenticado funcionario,
                          RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Entrada registrada.", () -> estoqueService.registrarEntrada(
                produtoId, funcionario.getId(), quantidade, motivo));
        return REDIRECT + "/" + produtoId;
    }

    @PostMapping("/{produtoId}/ajuste")
    public String ajuste(@PathVariable Long produtoId, @RequestParam int diferenca,
                         @RequestParam String motivo,
                         @AuthenticationPrincipal FuncionarioAutenticado funcionario,
                         RedirectAttributes atributos) {
        Mensagens.executar(atributos, "Ajuste registrado.", () -> estoqueService.ajustarEstoque(
                produtoId, funcionario.getId(), diferenca, motivo));
        return REDIRECT + "/" + produtoId;
    }
}
