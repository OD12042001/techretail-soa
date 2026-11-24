package com.techretail.techretail_notificacion.eventos;

/**
 * Sobre comun de los eventos de TechRetail (D8, S33).
 *
 * <p>El consumidor recibe exactamente {@code eventId}, {@code tipo},
 * {@code version}, {@code timestamp} y {@code payload}. El payload se
 * deserializa como mapa para no depender de las clases internas del
 * productor.</p>
 */
public record EventoEnvelope(String eventId, String tipo, int version, String timestamp, Object payload) {
}
