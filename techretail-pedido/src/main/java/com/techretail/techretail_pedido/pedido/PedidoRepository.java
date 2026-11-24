package com.techretail.techretail_pedido.pedido;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findConItemsById(Long id);

    @EntityGraph(attributePaths = "items")
    Optional<Pedido> findByClaveIdempotencia(String claveIdempotencia);

    @EntityGraph(attributePaths = "items")
    List<Pedido> findAllByOrderByFechaCreacionDescIdDesc();

    @EntityGraph(attributePaths = "items")
    List<Pedido> findByIdClienteOrderByFechaCreacionDescIdDesc(Long idCliente);
}
