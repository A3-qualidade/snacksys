package br.com.snacksys.pagamento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// As consultas são explícitas porque o getter getPedidoId() de Pagamento
// impede o Spring Data de derivar o caminho pedido.id pelo nome do método.
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    @Query("SELECT p FROM Pagamento p WHERE p.pedido.id = :pedidoId ORDER BY p.registradoEm DESC, p.id DESC")
    List<Pagamento> findByPedidoIdOrderByRegistradoEmDesc(@Param("pedidoId") Long pedidoId);

    @Query("SELECT COUNT(p) > 0 FROM Pagamento p WHERE p.pedido.id = :pedidoId AND p.status = :status")
    boolean existsByPedidoIdAndStatus(@Param("pedidoId") Long pedidoId, @Param("status") StatusPagamento status);

    @Query("SELECT p FROM Pagamento p WHERE p.pedido.id = :pedidoId AND p.status = :status ORDER BY p.id LIMIT 1")
    Optional<Pagamento> findFirstByPedidoIdAndStatus(@Param("pedidoId") Long pedidoId, @Param("status") StatusPagamento status);
}
