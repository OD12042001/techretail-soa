package com.techretail.techretail_facturacion_sunat.facturacion;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a {@code facturas}. */
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    Optional<Factura> findFirstByIdPedidoOrderByIdAsc(Long idPedido);

    List<Factura> findByIdPedidoOrderByIdAsc(Long idPedido);

    Optional<Factura> findByNumeroFactura(String numeroFactura);
}
