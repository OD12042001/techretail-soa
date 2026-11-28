package com.techretail.techretail_notificacion.notificacion;

import java.time.LocalDateTime;

/** Representacion publica de una notificacion (S40). */
public record NotificacionResponse(
        Long id,
        String tipoEvento,
        String canal,
        String mensaje,
        String estado,
        LocalDateTime fechaEnvio,
        Long idPedido) {
}
