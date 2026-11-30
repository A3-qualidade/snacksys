package br.com.snacksys.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.snacksys.estoque.Estoque;
import br.com.snacksys.estoque.EstoqueRepository;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.ItemPedido;
import br.com.snacksys.pedido.NomeCliente;
import br.com.snacksys.pedido.Pedido;
import br.com.snacksys.pedido.PedidoRepository;
import br.com.snacksys.pedido.RegraNegocioException;
import br.com.snacksys.pedido.TipoConsumo;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProdutoRepository produtoRepository;
    private final EstoqueRepository estoqueRepository;

    public PedidoService(PedidoRepository pedidoRepository,
                         ProdutoRepository produtoRepository,
                         EstoqueRepository estoqueRepository) {
        this.pedidoRepository = pedidoRepository;
        this.produtoRepository = produtoRepository;
        this.estoqueRepository = estoqueRepository;
    }

    @Transactional
    public Pedido criarPedido(UUID chaveIdempotencia, List<ItemSolicitado> itens,
                              String nomeChamada, TipoConsumo tipoConsumo) {
        if (chaveIdempotencia == null) {
            throw new RegraNegocioException("RN09", "chave de idempotência é obrigatória");
        }
        pedidoRepository.bloquearCriacao();
        Optional<Pedido> existente = pedidoRepository.findByChaveIdempotencia(chaveIdempotencia);
        if (existente.isPresent()) {
            return existente.get();
        }

        String nome = NomeCliente.validar(nomeChamada);
        List<ItemPedido> itensPedido = somarPorProduto(itens).entrySet().stream()
                .map(e -> montarItem(e.getKey(), e.getValue()))
                .toList();
        int numero = pedidoRepository.proximoNumeroChamada(LocalDate.now());
        return pedidoRepository.save(new Pedido(chaveIdempotencia, itensPedido, numero, nome, tipoConsumo));
    }

    // O limite de unidades vale por produto, somando linhas repetidas (RN16)
    private static Map<Long, Integer> somarPorProduto(List<ItemSolicitado> itens) {
        if (itens == null || itens.isEmpty()) {
            throw new RegraNegocioException("RN01", "pedido precisa de ao menos 1 item");
        }
        Map<Long, Integer> quantidades = new LinkedHashMap<>();
        for (ItemSolicitado item : itens) {
            if (item == null || item.produtoId() == null) {
                throw new RegraNegocioException("RN01", "todo item precisa de um produto");
            }
            if (item.quantidade() < ItemPedido.QUANTIDADE_MINIMA) {
                throw new RegraNegocioException("RN01", "a quantidade mínima por item é "
                        + ItemPedido.QUANTIDADE_MINIMA);
            }
            int total = quantidades.merge(item.produtoId(),
                    Math.min(item.quantidade(), ItemPedido.QUANTIDADE_MAXIMA + 1), Integer::sum);
            if (total > ItemPedido.QUANTIDADE_MAXIMA) {
                throw new RegraNegocioException("RN16", "máximo de "
                        + ItemPedido.QUANTIDADE_MAXIMA + " unidades por produto");
            }
        }
        return quantidades;
    }

    // O preço vem sempre do cadastro (RN03)
    private ItemPedido montarItem(Long produtoId, int quantidade) {
        Produto produto = produtoRepository.findById(produtoId)
                .filter(Produto::isDisponivelParaVenda)
                .orElseThrow(() -> new RegraNegocioException("RN14", "produto indisponível: " + produtoId));
        if (produto.isControlaEstoque()) {
            int saldo = estoqueRepository.findByProdutoId(produtoId).map(Estoque::getQuantidade).orElse(0);
            if (saldo < quantidade) {
                throw new RegraNegocioException("RN13", "estoque insuficiente de " + produto.getNome());
            }
        }
        return new ItemPedido(produtoId, quantidade, produto.getPreco());
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> buscarPorId(Long id) {
        return pedidoRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarTodos() {
        return pedidoRepository.findAll();
    }

    public record ItemSolicitado(Long produtoId, int quantidade) {
    }
}
