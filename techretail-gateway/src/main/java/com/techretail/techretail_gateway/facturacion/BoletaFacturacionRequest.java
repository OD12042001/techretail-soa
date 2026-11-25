package com.techretail.techretail_gateway.facturacion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Cuerpo JSON de entrada para la fachada REST -> SOAP de emision de comprobantes
 * en el ESB (D2, D9, P6).
 */
public record BoletaFacturacionRequest(
        @NotBlank(message = "es obligatorio")
        @Pattern(regexp = "\\d{11}", message = "debe tener exactamente 11 digitos")
        String ruc,

        @NotNull(message = "es obligatorio")
        @DecimalMin(value = "0.01", message = "debe ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "debe tener hasta 10 enteros y 2 decimales")
        BigDecimal monto,

        @NotBlank(message = "es obligatoria")
        @Size(max = 255, message = "no puede superar 255 caracteres")
        String descripcion,

        @Positive(message = "debe ser positivo")
        Long idPedido) {
}
