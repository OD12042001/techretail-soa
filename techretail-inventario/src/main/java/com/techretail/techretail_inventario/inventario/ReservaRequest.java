package com.techretail.techretail_inventario.inventario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/** Reserva multi-item de un pedido (S17, S18). */
public record ReservaRequest(

        @NotNull
        @Positive
        Long idPedido,

        @NotEmpty
        List<@Valid ReservaItemRequest> items) {
}
