package br.com.snacksys.service;

import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pagamento.FormaPagamento;
import br.com.snacksys.pagamento.Pagamento;
import br.com.snacksys.pagamento.PagamentoRepository;
import br.com.snacksys.pagamento.StatusPagamento;
import br.com.snacksys.pedido.ItemPedido;
import br.com.snacksys.pedido.Pedido;
import br.com.snacksys.pedido.PedidoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.pedido.StatusPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoOperacaoServiceTest {

    private PedidoOperacaoService service;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private PagamentoRepository pagamentoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private EstoqueService estoqueService;

    @BeforeEach
    void setUp() {
        service = new PedidoOperacaoService(pedidoRepository, pagamentoRepository, produtoRepository, estoqueService);
    }

    private Pedido criarPedidoValido() {
        ItemPedido item = new ItemPedido(1L, 2, new BigDecimal("7.90"));
        return new Pedido(UUID.randomUUID(), List.of(item));
    }

    @Test
    @DisplayName("RN05: Deve avançar status do pedido quando transição for válida")
    void avancarStatus_quandoTransicaoValida_atualizaStatusDoPedido() {
        Pedido pedido = criarPedidoValido();

        pedido.alterarStatus(StatusPedido.RECEBIDO);

        assertEquals(StatusPedido.RECEBIDO, pedido.getStatus());
    }

    @Test
    @DisplayName("RN05: Deve percorrer fluxo completo até ENTREGUE")
    void avancarStatus_quandoFluxoCompletoDeOperacao_percorreTodosOsEstados() {
        Pedido pedido = criarPedidoValido();

        pedido.alterarStatus(StatusPedido.RECEBIDO);
        assertEquals(StatusPedido.RECEBIDO, pedido.getStatus());

        pedido.alterarStatus(StatusPedido.EM_PREPARO);
        assertEquals(StatusPedido.EM_PREPARO, pedido.getStatus());

        pedido.alterarStatus(StatusPedido.PRONTO);
        assertEquals(StatusPedido.PRONTO, pedido.getStatus());

        pedido.alterarStatus(StatusPedido.ENTREGUE);
        assertEquals(StatusPedido.ENTREGUE, pedido.getStatus());
    }

    @Test
    @DisplayName("RN05: Deve lançar exceção ao tentar transição inválida")
    void avancarStatus_quandoTransicaoInvalida_lancaExcecao() {
        Pedido pedido = criarPedidoValido();

        assertThrows(RegraNegocioException.class, () ->
                pedido.alterarStatus(StatusPedido.PRONTO)
        );
    }

    @Test
    @DisplayName("RN07: Deve permitir cancelar pedido antes do preparo")
    void avancarStatus_quandoCanceladoAntesDoPreparo_atualizaParaCancelado() {
        Pedido pedido = criarPedidoValido();
        pedido.alterarStatus(StatusPedido.RECEBIDO);

        pedido.alterarStatus(StatusPedido.CANCELADO);

        assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
    }

    @Test
    @DisplayName("RN07: Deve impedir cancelamento quando pedido já está em preparo")
    void avancarStatus_quandoTentativaDeCancelarEmPreparo_lancaExcecao() {
        Pedido pedido = criarPedidoValido();
        pedido.alterarStatus(StatusPedido.RECEBIDO);
        pedido.alterarStatus(StatusPedido.EM_PREPARO);

        assertThrows(RegraNegocioException.class, () ->
                pedido.alterarStatus(StatusPedido.CANCELADO)
        );
    }

    @Test
    @DisplayName("RN05: Deve buscar pedido por ID, atualizar status e persistir via repositório")
    void avancarStatusPorId_quandoPedidoExiste_salvaStatusAtualizado() {
        Pedido pedido = new Pedido(UUID.randomUUID(), List.of(new ItemPedido(1L, 1, new BigDecimal("10.00"))), 55, "Ana");
        when(pagamentoRepository.existsByPedidoIdAndStatus(55L, StatusPagamento.APROVADO)).thenReturn(true);
        when(pedidoRepository.findById(55L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(pedido)).thenReturn(pedido);

        Pedido resultado = service.avancarStatus(55L, StatusPedido.RECEBIDO);

        assertEquals(StatusPedido.RECEBIDO, resultado.getStatus());
        assertEquals(55, resultado.getNumeroChamada());
        assertEquals("Ana", resultado.getNomeChamada());
        assertEquals(LocalDate.now(), resultado.getDataChamada());
        assertNotNull(resultado.getCriadoEm());
        assertNotNull(resultado.getAtualizadoEm());
        verify(pedidoRepository).save(pedido);
    }

    @Test
    @DisplayName("RN05: Deve lançar exceção quando ID do pedido não existir no repositório")
    void avancarStatusPorId_quandoPedidoInexistente_lancaExcecao() {
        when(pedidoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(RegraNegocioException.class, () ->
                service.avancarStatus(999L, StatusPedido.RECEBIDO)
        );
    }

    @Test
    @DisplayName("EP5: Deve listar fila ativa do dia e pedidos prontos para chamada")
    void listagensOperacaoEChamada_delegamParaRepositorioComDataAtual() {
        Pedido pedido = criarPedidoValido();
        when(pedidoRepository.findByDataChamadaAndStatusInOrderByCriadoEmAsc(eq(LocalDate.now()), any()))
                .thenReturn(List.of(pedido));
        when(pedidoRepository.findByDataChamadaAndStatusOrderByAtualizadoEmDesc(LocalDate.now(), StatusPedido.PRONTO))
                .thenReturn(List.of(pedido));

        assertEquals(1, service.listarFilaOperacaoDoDia().size());
        assertEquals(1, service.listarProntosParaChamadaDoDia().size());
    }

    @Test
    @DisplayName("RN36: Não deve receber pedido sem pagamento aprovado")
    void avancarStatus_paraRecebidoSemPagamento_lancaExcecao() {
        Pedido pedido = criarPedidoValido();
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        assertRegra("RN36", () -> service.avancarStatus(1L, StatusPedido.RECEBIDO));
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatus());
    }

    @Test
    @DisplayName("RN55: Cancelamento precisa de motivo")
    void cancelar_semMotivoOuPelaMudancaDeStatus_lancaExcecao() {
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(criarPedidoValido()));

        assertRegra("RN55", () -> service.avancarStatus(1L, StatusPedido.CANCELADO));
        assertRegra("RN55", () -> service.cancelar(1L, " ", 9L));
        assertRegra("RN55", () -> service.cancelar(1L, null, 9L));
        assertRegra("RN55", () -> service.cancelar(1L, "x".repeat(256), 9L));
    }

    @Test
    @DisplayName("RN55: Cancelar pedido pago registra reembolso e devolve estoque")
    void cancelar_pedidoPago_registraReembolsoEEstorno() {
        Pedido pedido = criarPedidoValido();
        pedido.alterarStatus(StatusPedido.RECEBIDO);
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));
        when(pagamentoRepository.findFirstByPedidoIdAndStatus(1L, StatusPagamento.APROVADO))
                .thenReturn(Optional.of(new Pagamento(pedido, FormaPagamento.PIX, StatusPagamento.APROVADO)));

        service.cancelar(1L, " Cliente desistiu ", 9L);

        assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
        assertEquals("Cliente desistiu", pedido.getMotivoCancelamento());
        assertEquals(9L, pedido.getCanceladoPor());
        verify(pagamentoRepository).save(argThat(p -> p.getStatus() == StatusPagamento.REEMBOLSADO));
        verify(estoqueService).estornarPedido(1L);
    }

    @Test
    @DisplayName("RN07: Cancelar em preparo é recusado")
    void cancelar_emPreparo_lancaExcecao() {
        Pedido pedido = criarPedidoValido();
        pedido.alterarStatus(StatusPedido.RECEBIDO);
        pedido.alterarStatus(StatusPedido.EM_PREPARO);
        when(pedidoRepository.findById(1L)).thenReturn(Optional.of(pedido));

        assertRegra("RN07", () -> service.cancelar(1L, "motivo", 9L));
        verify(estoqueService, never()).estornarPedido(any());
    }

    @Test
    @DisplayName("RN19: Totem abandonado cancela só pedido não pago")
    void cancelarAbandonado_afetaSomentePedidoNaoPago() {
        Pedido aberto = criarPedidoValido();
        Pedido pago = criarPedidoValido();
        pago.alterarStatus(StatusPedido.RECEBIDO);
        when(pedidoRepository.findByChaveIdempotencia(aberto.getChaveIdempotencia())).thenReturn(Optional.of(aberto));
        when(pedidoRepository.findByChaveIdempotencia(pago.getChaveIdempotencia())).thenReturn(Optional.of(pago));

        service.cancelarAbandonado(aberto.getChaveIdempotencia());
        service.cancelarAbandonado(pago.getChaveIdempotencia());

        assertEquals(StatusPedido.CANCELADO, aberto.getStatus());
        assertEquals(StatusPedido.RECEBIDO, pago.getStatus());
    }

    private static void assertRegra(String regra, org.junit.jupiter.api.function.Executable acao) {
        assertEquals(regra, assertThrows(RegraNegocioException.class, acao).getRegra());
    }
}
