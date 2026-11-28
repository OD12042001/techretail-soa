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
 * Peticion de cobro (D6).
 *
 * <p>Los datos sensibles de la tarjeta se validan pero no se persisten ni se
 * devuelven: al servicio solo le interesan los ultimos cuatro digitos para
 * aplicar la regla deterministica del simulador.</p>
 */
public record PagoRequest(
        @NotNull @Positive Long idPedido,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal monto,
        @NotBlank @Pattern(regexp = "(?i)TARJETA", message = "debe ser TARJETA") String metodo,
        @NotBlank @Pattern(regexp = "\\d{13,19}", message = "debe tener entre 13 y 19 digitos") String numeroTarjeta,
        @NotBlank @Size(max = 100) String titular,
        @NotBlank @Pattern(regexp = "(0[1-9]|1[0-2])/\\d{2}", message = "debe tener el formato MM/AA") String vencimiento,
        @NotBlank @Pattern(regexp = "\\d{3,4}", message = "debe tener 3 o 4 digitos") String cvv) {
}
