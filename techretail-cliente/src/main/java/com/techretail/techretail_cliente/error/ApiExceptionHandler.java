package com.techretail.techretail_cliente.error;

import com.techretail.techretail_cliente.cliente.ClienteDuplicadoException;
import com.techretail.techretail_cliente.cliente.ClienteNoEncontradoException;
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
 * Traduce las excepciones de clientes al sobre unico
 * {@code {"status","error","message"}} con las mismas cabeceras de seguridad
 * que el resto del sistema.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ClienteNoEncontradoException.class)
    ResponseEntity<ApiError> clienteNoEncontrado() {
        return respuesta(HttpStatus.NOT_FOUND, "Cliente no encontrado");
    }

    @ExceptionHandler(ClienteDuplicadoException.class)
    ResponseEntity<ApiError> clienteDuplicado(ClienteDuplicadoException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    /** Dos altas simultaneas del mismo email o documento: decide la V1. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> restriccionDeIntegridad() {
        return respuesta(HttpStatus.CONFLICT, "Ya existe un cliente con el mismo email o numero de documento");
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    ResponseEntity<ApiError> accesoDenegado(AccesoDenegadoException excepcion) {
        return respuesta(HttpStatus.FORBIDDEN, excepcion.getMessage());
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
