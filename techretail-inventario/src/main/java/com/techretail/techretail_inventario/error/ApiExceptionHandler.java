package com.techretail.techretail_inventario.error;

import com.techretail.techretail_inventario.inventario.EstadoReservaInvalidoException;
import com.techretail.techretail_inventario.inventario.InventarioDuplicadoException;
import com.techretail.techretail_inventario.inventario.InventarioNoEncontradoException;
import com.techretail.techretail_inventario.inventario.ReservaNoEncontradaException;
import com.techretail.techretail_inventario.inventario.StockInsuficienteException;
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
 * Traduce las excepciones del inventario al sobre unico
 * {@code {"status","error","message"}}.
 *
 * <p>El codigo estable {@code STOCK_INSUFICIENTE} viaja en {@code message}
 * porque el sobre comun no tiene campo {@code codigo} (S17).</p>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InventarioNoEncontradoException.class)
    ResponseEntity<ApiError> inventarioNoEncontrado(InventarioNoEncontradoException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion.getMessage());
    }

    @ExceptionHandler(ReservaNoEncontradaException.class)
    ResponseEntity<ApiError> reservaNoEncontrada(ReservaNoEncontradaException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion.getMessage());
    }

    @ExceptionHandler(InventarioDuplicadoException.class)
    ResponseEntity<ApiError> inventarioDuplicado(InventarioDuplicadoException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    @ExceptionHandler(StockInsuficienteException.class)
    ResponseEntity<ApiError> stockInsuficiente(StockInsuficienteException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    @ExceptionHandler(EstadoReservaInvalidoException.class)
    ResponseEntity<ApiError> estadoReservaInvalido(EstadoReservaInvalidoException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion.getMessage());
    }

    /** Dos altas simultaneas del mismo par producto/tienda: decide la V1. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> restriccionDeIntegridad() {
        return respuesta(HttpStatus.CONFLICT, "Ya existe inventario para ese producto y tienda");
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
