package com.techretail.techretail_gateway.error;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Manejador JSON uniforme para los endpoints locales de UDDI y fachada SOAP del
 * Gateway, sin interferir con el dispatch de {@code MonitoreoAuditoriaController}.
 */
@RestControllerAdvice(basePackages = {
        "com.techretail.techretail_gateway.registro",
        "com.techretail.techretail_gateway.facturacion"
})
public class ApiExceptionHandler {

    @ExceptionHandler(GatewayNegocioException.class)
    public ResponseEntity<ApiError> manejarNegocio(GatewayNegocioException ex) {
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

    @ExceptionHandler({DuplicateKeyException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> manejarDuplicado() {
        return construir(HttpStatus.CONFLICT, "Conflicto de datos: el servicio ya se encuentra registrado");
    }

    private static ResponseEntity<ApiError> construir(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), mensaje));
    }
}
