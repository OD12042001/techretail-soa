package com.techretail.techretail_inventario.inventario;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Items de reserva agrupados por cabecera. */
public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByCabeceraIdOrderByIdAsc(Long idReserva);
}
