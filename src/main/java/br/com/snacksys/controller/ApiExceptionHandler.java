package br.com.snacksys.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;

/** Respostas tratadas para entradas inválidas e conflitos na API (RNF-15). */
@RestControllerAdvice(assignableTypes = {PedidoController.class, PagamentoController.class, TotemController.class})
public class ApiExceptionHandler {

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String, String>> tratarEntradaInvalida() {
        return resposta(HttpStatus.BAD_REQUEST, "REQUISICAO", "requisição inválida");
    }

    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<Map<String, String>> tratarConflito() {
        return resposta(HttpStatus.CONFLICT, "CONFLITO", "o pedido foi alterado por outra operação");
    }

    private static ResponseEntity<Map<String, String>> resposta(HttpStatus status, String regra, String erro) {
        return ResponseEntity.status(status).body(Map.of("regra", regra, "erro", erro));
    }
}
