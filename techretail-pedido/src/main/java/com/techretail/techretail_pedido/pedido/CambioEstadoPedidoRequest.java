package com.techretail.techretail_pedido.pedido;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambioEstadoPedidoRequest(
        @NotBlank(message = "es obligatorio") String estado,
        @Size(max = 255, message = "no puede superar 255 caracteres") String motivo,
        @Size(max = 30, message = "no puede superar 30 caracteres") String numeroFactura) {
}
