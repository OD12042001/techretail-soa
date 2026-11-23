package com.techretail.techretail_inventario.inventario;

import org.springframework.data.jpa.repository.JpaRepository;

/** Cabeceras de reserva; el id es el {@code idReserva} del contrato. */
public interface ReservaCabeceraRepository extends JpaRepository<ReservaCabecera, Long> {
}
