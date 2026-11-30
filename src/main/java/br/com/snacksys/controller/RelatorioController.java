package br.com.snacksys.controller;

import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.relatorio.RelatorioService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class RelatorioController {

    private static final int DIAS_PADRAO = 30;

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/gestao/relatorios")
    public String exibir(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            Model model) {
        LocalDate ate = fim != null ? fim : LocalDate.now();
        LocalDate de = inicio != null ? inicio : ate.minusDays(DIAS_PADRAO - 1L);
        model.addAttribute("inicio", de);
        model.addAttribute("fim", ate);
        try {
            model.addAttribute("relatorio", relatorioService.gerar(de, ate));
        } catch (RegraNegocioException e) {
            model.addAttribute(Mensagens.ERRO, e.getMessage());
        }
        return "gestao/relatorios";
    }
}
