package com.techretail.techretail_pago.pago;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Peticion interna de cobro servicio-a-servicio desde {@code techretail-pedido}
 * (D3, D6, P5).
 *
 * <p>Permite enviar {@code idCliente} explicito para preservar la propiedad del
 * recurso ({@code GET /api/pagos/**}) y la correlacion de notificaciones sin
 * reenviar el JWT del cliente final.</p>
 */
public record PagoInternoRequest(
        @NotNull @Positive Long idPedido,
        @Positive Long idCliente,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal monto,
        @NotBlank @Pattern(regexp = "(?i)TARJETA", message = "debe ser TARJETA") String metodo,
        @NotBlank @Pattern(regexp = "\\d{13,19}", message = "debe tener entre 13 y 19 digitos") String numeroTarjeta,
        @NotBlank @Size(max = 100) String titular,
        @NotBlank @Pattern(regexp = "(0[1-9]|1[0-2])/\\d{2}", message = "debe tener el formato MM/AA") String vencimiento,
        @NotBlank @Pattern(regexp = "\\d{3,4}", message = "debe tener 3 o 4 digitos") String cvv) {

    PagoRequest aPagoRequest() {
        return new PagoRequest(idPedido, monto, metodo, numeroTarjeta, titular, vencimiento, cvv);
    }
}
