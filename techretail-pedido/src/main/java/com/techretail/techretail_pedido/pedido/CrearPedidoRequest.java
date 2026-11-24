package com.techretail.techretail_pedido.pedido;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * Solicitud de creacion de pedido y ejecucion de la saga en un solo paso (D2, D4, D6, P5).
 *
 * <p>El cliente nunca envia precios ni totales: el servidor los calcula con el
 * catalogo oficial. Los datos de tarjeta se aceptan en la raiz o agrupados en
 * {@code pago} y nunca se persisten en {@code db_pedido}.</p>
 */
public record CrearPedidoRequest(
        @Positive(message = "debe ser positivo") Long idCliente,
        @NotEmpty(message = "debe contener al menos un item") List<@NotNull @Valid ItemPedidoRequest> items,
        String metodoPago,
        String ruc,
        String numeroTarjeta,
        String marca,
        @Positive(message = "debe ser positivo") Integer cuotas,
        String titular,
        String vencimiento,
        String cvv,
        @Valid DatosPagoRequest pago) {

    public record ItemPedidoRequest(
            @NotNull(message = "es obligatorio") @Positive(message = "debe ser positivo") Long idProducto,
            @Positive(message = "debe ser positivo") Long idTienda,
            @NotNull(message = "es obligatorio") @Positive(message = "debe ser mayor a cero") Integer cantidad) {
    }

    public record DatosPagoRequest(
            String numeroTarjeta,
            String marca,
            @Positive(message = "debe ser positivo") Integer cuotas,
            String titular,
            String vencimiento,
            String cvv) {
    }

    public String numeroTarjetaEfectivo() {
        return preferir(numeroTarjeta, pago != null ? pago.numeroTarjeta() : null);
    }

    public String marcaEfectiva() {
        return preferir(marca, pago != null ? pago.marca() : null);
    }

    public Integer cuotasEfectivas() {
        if (cuotas != null) {
            return cuotas;
        }
        return pago != null && pago.cuotas() != null ? pago.cuotas() : 1;
    }

    public String titularEfectivo() {
        return preferir(titular, pago != null ? pago.titular() : null);
    }

    public String vencimientoEfectivo() {
        return preferir(vencimiento, pago != null ? pago.vencimiento() : null);
    }

    public String cvvEfectivo() {
        return preferir(cvv, pago != null ? pago.cvv() : null);
    }

    private static String preferir(String primario, String secundario) {
        if (primario != null && !primario.isBlank()) {
            return primario.trim();
        }
        if (secundario != null && !secundario.isBlank()) {
            return secundario.trim();
        }
        return null;
    }
}
