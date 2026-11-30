package br.com.snacksys.produto;

import br.com.snacksys.estoque.Estoque;
import br.com.snacksys.estoque.EstoqueRepository;
import br.com.snacksys.estoque.Produto;
import br.com.snacksys.estoque.ProdutoRepository;
import br.com.snacksys.pedido.ItemPedido;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Monta o cardápio exibido no totem, com as vitrines e a disponibilidade de cada produto. */
@Service
public class CardapioService {

    private static final int TAMANHO_MAIS_PEDIDOS = 8;
    private static final int TAMANHO_NOVIDADES = 4;

    private final ProdutoRepository produtoRepository;
    private final EstoqueRepository estoqueRepository;

    public CardapioService(ProdutoRepository produtoRepository, EstoqueRepository estoqueRepository) {
        this.produtoRepository = produtoRepository;
        this.estoqueRepository = estoqueRepository;
    }

    @Transactional(readOnly = true)
    public Cardapio montar() {
        Map<Long, Integer> saldos = estoqueRepository.findAll().stream()
                .collect(Collectors.toMap(Estoque::getProdutoId, Estoque::getQuantidade));
        List<Produto> produtos = produtoRepository.findAll().stream()
                .filter(Produto::isDisponivelParaVenda)
                .sorted(Comparator.comparing(Produto::getId))
                .toList();

        List<CategoriaCardapio> categorias = produtos.stream()
                .map(Produto::getCategoria)
                .map(c -> new CategoriaCardapio(c.getId(), c.getNome()))
                .distinct()
                .sorted(Comparator.comparing(CategoriaCardapio::id))
                .toList();
        List<ProdutoCardapio> itens = produtos.stream()
                .map(p -> new ProdutoCardapio(p.getId(), p.getCategoria().getId(), p.getNome(), p.getDescricao(),
                        p.getPreco(), p.getImagemUrl(), maximoPorPedido(p, saldos)))
                .toList();
        return new Cardapio(categorias, itens, maisPedidos(produtos), novidades(produtos));
    }

    // Zero significa esgotado (RN13)
    private static int maximoPorPedido(Produto produto, Map<Long, Integer> saldos) {
        if (!produto.isControlaEstoque()) {
            return ItemPedido.QUANTIDADE_MAXIMA;
        }
        return Math.min(ItemPedido.QUANTIDADE_MAXIMA, saldos.getOrDefault(produto.getId(), 0));
    }

    // Completa com os primeiros do cadastro enquanto não há vendas suficientes
    private List<Long> maisPedidos(List<Produto> produtos) {
        List<Long> disponiveis = produtos.stream().map(Produto::getId).toList();
        return Stream.concat(produtoRepository.idsMaisVendidos().stream(), disponiveis.stream())
                .filter(disponiveis::contains)
                .distinct()
                .limit(TAMANHO_MAIS_PEDIDOS)
                .toList();
    }

    private static List<Long> novidades(List<Produto> produtos) {
        return produtos.stream()
                .map(Produto::getId)
                .sorted(Comparator.reverseOrder())
                .limit(TAMANHO_NOVIDADES)
                .toList();
    }

    public record Cardapio(List<CategoriaCardapio> categorias, List<ProdutoCardapio> produtos,
                           List<Long> maisPedidos, List<Long> novidades) {
    }

    public record CategoriaCardapio(Long id, String nome) {
    }

    public record ProdutoCardapio(Long id, Long categoriaId, String nome, String descricao,
                                  BigDecimal preco, String imagemUrl, int maximo) {
    }
}
