package com.techretail.techretail_inventario.inventario;

import java.time.LocalDateTime;
import java.util.List;

/** Reserva devuelta por {@code /internal/inventario/reservas} (S18). */
public record ReservaResponse(

        Long idReserva,

        Long idPedido,

        String estado,

        List<ReservaItemResponse> items,

        LocalDateTime fechaReserva) {
}
