package br.com.snacksys.controller;

import br.com.snacksys.produto.CardapioService;
import br.com.snacksys.produto.CardapioService.Cardapio;
import br.com.snacksys.service.PedidoOperacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.UUID;

@Controller
public class TotemController {

    private final CardapioService cardapioService;
    private final PedidoOperacaoService operacaoService;

    public TotemController(CardapioService cardapioService, PedidoOperacaoService operacaoService) {
        this.cardapioService = cardapioService;
        this.operacaoService = operacaoService;
    }

    @GetMapping("/totem")
    public String exibirTotem() {
        return "totem";
    }

    @GetMapping("/totem/api/cardapio")
    @ResponseBody
    public Cardapio cardapio() {
        return cardapioService.montar();
    }

    // A chave só é conhecida pelo totem que criou o pedido
    @PostMapping("/totem/api/pedidos/{chave}/cancelar")
    public ResponseEntity<Void> cancelarAbandonado(@PathVariable UUID chave) {
        operacaoService.cancelarAbandonado(chave);
        return ResponseEntity.noContent().build();
    }
}
