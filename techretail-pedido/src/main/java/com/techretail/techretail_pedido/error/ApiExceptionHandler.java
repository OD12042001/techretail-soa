package com.techretail.techretail_pedido.error;

import com.techretail.techretail_pedido.integracion.IntegracionException;
import com.techretail.techretail_pedido.pedido.PedidoNegocioException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(PedidoNegocioException.class)
    public ResponseEntity<ApiError> manejarNegocio(PedidoNegocioException ex) {
        return construir(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> manejarValidacion(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("Peticion invalida");
        return construir(HttpStatus.BAD_REQUEST, detalle);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> manejarFormato() {
        return construir(HttpStatus.BAD_REQUEST, "Cuerpo o parametro de peticion invalido");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> manejarIntegridad() {
        return construir(HttpStatus.CONFLICT, "Conflicto de datos: la operacion viola una restriccion");
    }

    @ExceptionHandler(IntegracionException.class)
    public ResponseEntity<ApiError> manejarIntegracion(IntegracionException ex) {
        return construir(HttpStatus.BAD_GATEWAY, "Servicio dependiente no disponible: " + ex.getServicio());
    }

    private static ResponseEntity<ApiError> construir(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), mensaje));
    }
}
