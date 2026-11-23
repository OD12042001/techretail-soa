package com.techretail.techretail_pago.error;

import com.techretail.techretail_pago.pago.AccesoDenegadoException;
import com.techretail.techretail_pago.pago.IdempotenciaConflictoException;
import com.techretail.techretail_pago.pago.PagoNoEncontradoException;
import com.techretail.techretail_pago.pago.SolicitudInvalidaException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduce las excepciones del pago al sobre unico
 * {@code {"status","error","message"}}. Nunca expone datos de la tarjeta.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(PagoNoEncontradoException.class)
    ResponseEntity<ApiError> pagoNoEncontrado(PagoNoEncontradoException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    ResponseEntity<ApiError> accesoDenegado(AccesoDenegadoException excepcion) {
        return respuesta(HttpStatus.FORBIDDEN, excepcion.getMessage());
    }

    @ExceptionHandler(IdempotenciaConflictoException.class)
    ResponseEntity<ApiError> idempotenciaEnConflicto(IdempotenciaConflictoException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    ResponseEntity<ApiError> solicitudInvalida(SolicitudInvalidaException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, excepcion.getMessage());
    }

    /** Dos cobros simultaneos con la misma clave: decide el indice unico. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> restriccionDeIntegridad() {
        return respuesta(HttpStatus.CONFLICT, "La clave de idempotencia ya fue registrada");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validacionFallida(MethodArgumentNotValidException excepcion) {
        FieldError error = excepcion.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
        String detalle = error == null
                ? "revise los datos enviados"
                : error.getField() + " " + error.getDefaultMessage();
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud invalida: " + detalle);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> cuerpoIlegible() {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud invalida: el cuerpo JSON no se puede leer");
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
