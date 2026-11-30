package br.com.snacksys.pedido;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByDataChamadaAndStatusInOrderByCriadoEmAsc(LocalDate dataChamada, Collection<StatusPedido> statuses);

    List<Pedido> findByDataChamadaAndStatusOrderByAtualizadoEmDesc(LocalDate dataChamada, StatusPedido status);

    List<Pedido> findByDataChamadaOrderByCriadoEmDesc(LocalDate dataChamada);

    Optional<Pedido> findByChaveIdempotencia(UUID chaveIdempotencia);

    @Query("SELECT COALESCE(MAX(p.numeroChamada), 0) + 1 FROM Pedido p WHERE p.dataChamada = :data")
    int proximoNumeroChamada(@Param("data") LocalDate data);

    // Serializa a criação de pedidos até o fim da transação, para que o número
    // do dia seja sequencial (RN27) e a chave não seja gravada duas vezes (RN09)
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(724001)", nativeQuery = true)
    Integer bloquearCriacao();
}
