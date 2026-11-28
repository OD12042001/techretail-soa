package com.techretail.techretail_producto.producto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * El fallo de integridad que ZAP provocaba con un caracter nulo no debe
 * escapar como 500: el contrato estable es 409 sin detalle tecnico.
 */
class ApiExceptionHandlerTests {

    @Test
    void unaViolacionDeIntegridadDevuelve409SinDetalleTecnico() {
        ResponseEntity<ApiExceptionHandler.ApiError> respuesta =
                new ApiExceptionHandler().conflictoDeIntegridad(
                        new DataIntegrityViolationException("detalle interno que no debe salir"));

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().status()).isEqualTo(409);
        assertThat(respuesta.getBody().message()).doesNotContain("detalle interno");
    }
}
