package com.techretail.techretail_inventario.seguridad;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/**
 * Respuestas de error de seguridad en JSON.
 *
 * <p>Los mensajes son constantes del codigo: nunca se reenvia al cliente el
 * motivo tecnico de un fallo de seguridad ni datos del token.</p>
 */
public final class ApiErrorWriter {

    private ApiErrorWriter() {
    }

    public static void escribir(HttpServletResponse response, HttpStatus status, String mensaje) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        // Este writer corre antes de HeaderWriterFilter: las cabeceras de
        // seguridad de la cadena no se aplican, se fijan aqui.
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Cross-Origin-Resource-Policy", "same-origin");
        response.getWriter().write("{\"status\":%d,\"error\":\"%s\",\"message\":\"%s\"}"
                .formatted(status.value(), status.getReasonPhrase(), mensaje));
    }
}
