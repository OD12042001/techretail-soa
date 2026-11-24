package com.techretail.techretail_inventario.eventos;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Sobre comun de los eventos de TechRetail (D8, S33).
 *
 * <p>Todos los servicios publican la misma forma para que los consumidores no
 * dependan de clases internas: {@code eventId}, {@code tipo}, {@code version},
 * {@code timestamp} y {@code payload}. El identificador permite la
 * idempotencia del lado del consumidor.</p>
 */
public record EventoEnvelope(String eventId, String tipo, int version, String timestamp, Object payload) {

    public static final int VERSION_ACTUAL = 1;

    public static EventoEnvelope de(String tipo, Object payload) {
        return new EventoEnvelope(
                UUID.randomUUID().toString(),
                tipo,
                VERSION_ACTUAL,
                OffsetDateTime.now().toString(),
                payload);
    }
}
