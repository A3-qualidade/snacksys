package br.com.snacksys.cliente;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    List<Cliente> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    Optional<Cliente> findByCpf(String cpf);

    @Query("SELECT COUNT(p) > 0 FROM Pedido p WHERE p.clienteId = :clienteId")
    boolean possuiPedidos(@Param("clienteId") Long clienteId);
}
