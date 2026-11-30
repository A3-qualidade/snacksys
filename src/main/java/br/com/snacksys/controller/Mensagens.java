package br.com.snacksys.controller;

import br.com.snacksys.pedido.RegraNegocioException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Executa uma ação das telas internas e guarda a mensagem exibida após o redirecionamento. */
final class Mensagens {

    static final String SUCESSO = "sucesso";
    static final String ERRO = "erro";

    private Mensagens() {
    }

    static void executar(RedirectAttributes atributos, String mensagemSucesso, Runnable acao) {
        try {
            acao.run();
            atributos.addFlashAttribute(SUCESSO, mensagemSucesso);
        } catch (RegraNegocioException | IllegalArgumentException | IllegalStateException e) {
            atributos.addFlashAttribute(ERRO, e.getMessage());
        } catch (OptimisticLockingFailureException e) {
            atributos.addFlashAttribute(ERRO, "O pedido foi alterado por outra operação. Tente de novo.");
        }
    }
}
