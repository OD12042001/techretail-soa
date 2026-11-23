package com.techretail.techretail_inventario.inventario;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Ajuste manual de stock (S16). {@code stock} no puede quedar por debajo de
 * {@code stockReservado}: el servicio responde {@code 409}.
 */
public record AjusteStockRequest(

        @NotNull
        @PositiveOrZero
        Integer stock,

        @NotNull
        @PositiveOrZero
        Integer stockMinimo) {
}
