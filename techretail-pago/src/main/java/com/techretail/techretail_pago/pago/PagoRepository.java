package com.techretail.techretail_pago.pago;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a {@code pagos}. La idempotencia se resuelve por clave unica. */
public interface PagoRepository extends JpaRepository<Pago, Long> {

    Optional<Pago> findByClaveIdempotencia(String claveIdempotencia);

    Optional<Pago> findFirstByIdPedidoAndEstadoOrderByIdAsc(Long idPedido, String estado);

    List<Pago> findByIdPedidoOrderByIdAsc(Long idPedido);

    boolean existsByIdPedidoAndEstado(Long idPedido, String estado);
}
