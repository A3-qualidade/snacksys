package br.com.snacksys.service;

import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pagamento.Pagamento;
import br.com.snacksys.pagamento.PagamentoRepository;
import br.com.snacksys.pagamento.StatusPagamento;
import br.com.snacksys.pedido.Pedido;
import br.com.snacksys.pedido.PedidoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.pedido.StatusPedido;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PedidoOperacaoService {

    private static final String MOTIVO_ABANDONO = "Totem abandonado ou pedido recomeçado pelo cliente";

    private final PedidoRepository pedidoRepository;
    private final PagamentoRepository pagamentoRepository;
    private final ProdutoRepository produtoRepository;
    private final EstoqueService estoqueService;

    public PedidoOperacaoService(PedidoRepository pedidoRepository,
                                 PagamentoRepository pagamentoRepository,
                                 ProdutoRepository produtoRepository,
                                 EstoqueService estoqueService) {
        this.pedidoRepository = pedidoRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.produtoRepository = produtoRepository;
        this.estoqueService = estoqueService;
    }

    @Transactional
    public Pedido avancarStatus(Long pedidoId, StatusPedido novoStatus) {
        Pedido pedido = buscar(pedidoId);
        if (novoStatus == StatusPedido.CANCELADO) {
            throw new RegraNegocioException("RN55", "o cancelamento exige um motivo");
        }
        if (novoStatus == StatusPedido.RECEBIDO
                && !pagamentoRepository.existsByPedidoIdAndStatus(pedidoId, StatusPagamento.APROVADO)) {
            throw new RegraNegocioException("RN36", "o pedido ainda não tem pagamento aprovado");
        }
        pedido.alterarStatus(novoStatus);
        return pedidoRepository.save(pedido);
    }

    /** Cancela com motivo e, se já houve pagamento, registra o reembolso e devolve o estoque. */
    @Transactional
    public void cancelar(Long pedidoId, String motivo, Long funcionarioId) {
        Pedido pedido = buscar(pedidoId);
        pedido.cancelar(motivo, funcionarioId);
        pedidoRepository.save(pedido);
        pagamentoRepository.findFirstByPedidoIdAndStatus(pedidoId, StatusPagamento.APROVADO)
                .ifPresent(pago -> pagamentoRepository.save(
                        new Pagamento(pedido, pago.getForma(), StatusPagamento.REEMBOLSADO)));
        estoqueService.estornarPedido(pedidoId);
    }

    /** Cancela o pedido não pago de um totem abandonado (RN19). Pedido já pago não é afetado. */
    @Transactional
    public void cancelarAbandonado(UUID chaveIdempotencia) {
        pedidoRepository.findByChaveIdempotencia(chaveIdempotencia)
                .filter(pedido -> pedido.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO)
                .ifPresent(pedido -> {
                    pedido.cancelar(MOTIVO_ABANDONO, null);
                    pedidoRepository.save(pedido);
                });
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarFilaOperacaoDoDia() {
        return pedidoRepository.findByDataChamadaAndStatusInOrderByCriadoEmAsc(
                LocalDate.now(),
                List.of(StatusPedido.AGUARDANDO_PAGAMENTO, StatusPedido.RECEBIDO, StatusPedido.EM_PREPARO, StatusPedido.PRONTO)
        );
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarProntosParaChamadaDoDia() {
        return pedidoRepository.findByDataChamadaAndStatusOrderByAtualizadoEmDesc(
                LocalDate.now(),
                StatusPedido.PRONTO
        );
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarHistorico(LocalDate data) {
        return pedidoRepository.findByDataChamadaOrderByCriadoEmDesc(data);
    }

    @Transactional(readOnly = true)
    public Map<Long, String> nomesDosProdutos() {
        return produtoRepository.findAll().stream()
                .collect(Collectors.toMap(Produto::getId, Produto::getNome));
    }

    private Pedido buscar(Long pedidoId) {
        return pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RegraNegocioException("RN05", "pedido não encontrado: " + pedidoId));
    }
}
