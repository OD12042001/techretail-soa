package com.techretail.techretail_pedido.pedido;

import jakarta.validation.constraints.Size;

public record DevolucionRequest(
        @Size(max = 255, message = "no puede superar 255 caracteres") String motivo) {
}
