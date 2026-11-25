package com.techretail.techretail_gateway.error;

import org.springframework.http.HttpStatus;

public class GatewayNegocioException extends RuntimeException {

    private final HttpStatus status;

    public GatewayNegocioException(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
