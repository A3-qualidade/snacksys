package br.com.snacksys.estoque;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    @Query(value = """
            SELECT controla_estoque
            FROM produtos
            WHERE id = :produtoId
            """, nativeQuery = true)
    Optional<Boolean> consultarControleEstoque(
            @Param("produtoId") Long produtoId
    );

    List<Produto> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    boolean existsByCategoriaId(Long categoriaId);

    // Verifica se o produto já entrou em algum pedido (RN15)
    @Query("SELECT COUNT(i) > 0 FROM ItemPedido i WHERE i.produtoId = :produtoId")
    boolean possuiPedidos(@Param("produtoId") Long produtoId);

    // Produtos mais vendidos, para a vitrine "Mais pedidos"
    @Query(value = """
            SELECT i.produto_id
            FROM itens_pedido i
            JOIN pedidos p ON p.id = i.pedido_id
            WHERE p.status IN ('RECEBIDO', 'EM_PREPARO', 'PRONTO', 'ENTREGUE')
            GROUP BY i.produto_id
            ORDER BY SUM(i.quantidade) DESC, i.produto_id
            """, nativeQuery = true)
    List<Long> idsMaisVendidos();
}
