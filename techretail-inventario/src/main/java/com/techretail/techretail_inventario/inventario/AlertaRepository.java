package com.techretail.techretail_inventario.inventario;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Alertas de stock bajo (S19). */
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    boolean existsByIdProductoAndIdTiendaAndEstado(Long idProducto, Long idTienda, String estado);

    List<Alerta> findAllByOrderByFechaDesc();
}
