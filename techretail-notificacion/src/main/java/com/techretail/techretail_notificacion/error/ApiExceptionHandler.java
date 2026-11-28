package com.techretail.techretail_notificacion.error;

import com.techretail.techretail_notificacion.notificacion.AccesoDenegadoException;
import com.techretail.techretail_notificacion.notificacion.EventoInvalidoException;
import com.techretail.techretail_notificacion.notificacion.NotificacionNoEncontradaException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduce las excepciones de notificaciones al sobre unico
 * {@code {"status","error","message"}}.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotificacionNoEncontradaException.class)
    ResponseEntity<ApiError> notificacionNoEncontrada(NotificacionNoEncontradaException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    ResponseEntity<ApiError> accesoDenegado(AccesoDenegadoException excepcion) {
        return respuesta(HttpStatus.FORBIDDEN, excepcion.getMessage());
    }

    @ExceptionHandler(EventoInvalidoException.class)
    ResponseEntity<ApiError> eventoInvalido(EventoInvalidoException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, excepcion.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> parametroInvalido() {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud invalida: el identificador no es valido");
    }

    private static ResponseEntity<ApiError> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("X-Frame-Options", "DENY")
                .header("Cross-Origin-Resource-Policy", "same-origin")
                .body(new ApiError(status.value(), status.getReasonPhrase(), mensaje));
    }
}
