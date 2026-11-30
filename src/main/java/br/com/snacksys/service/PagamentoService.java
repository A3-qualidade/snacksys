package br.com.snacksys.service;

import br.com.snacksys.estoque.EstoqueService;
import br.com.snacksys.pagamento.FormaPagamento;
import br.com.snacksys.pagamento.Pagamento;
import br.com.snacksys.pagamento.PagamentoRepository;
import br.com.snacksys.pagamento.StatusPagamento;
import br.com.snacksys.pedido.ItemPedido;
import br.com.snacksys.pedido.Pedido;
import br.com.snacksys.pedido.PedidoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.pedido.StatusPedido;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class PagamentoService {
    private final PedidoRepository pedidoRepository;
    private final PagamentoRepository pagamentoRepository;
    private final EstoqueService estoqueService;

    public PagamentoService(PedidoRepository pedidoRepository, PagamentoRepository pagamentoRepository,
                            EstoqueService estoqueService) {
        this.pedidoRepository = pedidoRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.estoqueService = estoqueService;
    }

    @Transactional
    public Pagamento registrar(Long pedidoId, FormaPagamento forma, StatusPagamento resultado) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RegraNegocioException("RN10", "pedido não encontrado: " + pedidoId));
        if (pedido.getStatus() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new RegraNegocioException("RN10", "pedido não está aguardando pagamento");
        }
        if (forma == null) {
            throw new RegraNegocioException("RN10", "forma de pagamento é obrigatória");
        }
        if (resultado != StatusPagamento.APROVADO && resultado != StatusPagamento.RECUSADO) {
            throw new RegraNegocioException("RN10", "informe um resultado simulado: APROVADO ou RECUSADO");
        }
        Pagamento pagamento = pagamentoRepository.save(new Pagamento(pedido, forma, resultado));
        if (resultado == StatusPagamento.APROVADO) {
            pedido.alterarStatus(StatusPedido.RECEBIDO);
            pedidoRepository.save(pedido);
            baixarEstoque(pedido, pedidoId);
        }
        return pagamento;
    }

    // Baixa em ordem de produto, para que pagamentos simultâneos não se bloqueiem (RN51)
    private void baixarEstoque(Pedido pedido, Long pedidoId) {
        List<ItemPedido> itens = pedido.getItens().stream()
                .sorted(Comparator.comparing(ItemPedido::getProdutoId))
                .toList();
        try {
            itens.forEach(item -> estoqueService.baixarEstoque(pedidoId, item.getProdutoId(), item.getQuantidade()));
        } catch (IllegalStateException e) {
            throw new RegraNegocioException("RN44", "um item do pedido acabou no estoque");
        }
    }

    @Transactional(readOnly = true)
    public List<Pagamento> listarPorPedido(Long pedidoId) {
        if (!pedidoRepository.existsById(pedidoId)) {
            throw new RegraNegocioException("RN10", "pedido não encontrado: " + pedidoId);
        }
        return pagamentoRepository.findByPedidoIdOrderByRegistradoEmDesc(pedidoId);
    }
}
