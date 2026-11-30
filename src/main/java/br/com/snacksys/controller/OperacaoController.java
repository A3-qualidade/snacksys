package br.com.snacksys.controller;

import br.com.snacksys.funcionario.FuncionarioAutenticado;
import br.com.snacksys.pedido.StatusPedido;
import br.com.snacksys.service.PedidoOperacaoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class OperacaoController {

    private static final String REDIRECT_OPERACAO = "redirect:/operacao";

    private final PedidoOperacaoService operacaoService;

    public OperacaoController(PedidoOperacaoService operacaoService) {
        this.operacaoService = operacaoService;
    }

    @GetMapping("/operacao")
    public String painelOperacao(Model model) {
        model.addAttribute("pedidos", operacaoService.listarFilaOperacaoDoDia());
        model.addAttribute("nomes", operacaoService.nomesDosProdutos());
        return "operacao";
    }

    @PostMapping("/operacao/pedidos/{id}/status")
    public String alterarStatus(@PathVariable Long id,
                                @RequestParam StatusPedido novoStatus,
                                RedirectAttributes redirectAttributes) {
        Mensagens.executar(redirectAttributes, "Pedido atualizado para " + novoStatus + ".",
                () -> operacaoService.avancarStatus(id, novoStatus));
        return REDIRECT_OPERACAO;
    }

    @PostMapping("/operacao/pedidos/{id}/cancelar")
    public String cancelar(@PathVariable Long id,
                           @RequestParam String motivo,
                           @AuthenticationPrincipal FuncionarioAutenticado funcionario,
                           RedirectAttributes redirectAttributes) {
        Mensagens.executar(redirectAttributes, "Pedido cancelado.",
                () -> operacaoService.cancelar(id, motivo, funcionario.getId()));
        return REDIRECT_OPERACAO;
    }

    @GetMapping("/operacao/historico")
    public String historico(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                            Model model) {
        LocalDate dia = data != null ? data : LocalDate.now();
        model.addAttribute("data", dia);
        model.addAttribute("pedidos", operacaoService.listarHistorico(dia));
        model.addAttribute("nomes", operacaoService.nomesDosProdutos());
        return "historico";
    }

    @GetMapping("/chamada")
    public String telaChamada(Model model) {
        model.addAttribute("pedidosProntos", operacaoService.listarProntosParaChamadaDoDia());
        return "chamada";
    }
}
