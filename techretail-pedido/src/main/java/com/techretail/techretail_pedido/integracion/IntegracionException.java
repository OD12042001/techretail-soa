package com.techretail.techretail_pedido.integracion;

/**
 * Fallo controlado al invocar un servicio REST externo desde la saga.
 */
public class IntegracionException extends RuntimeException {

    private final String servicio;
    private final int codigoHttp;

    public IntegracionException(String servicio, int codigoHttp, String mensaje) {
        super(mensaje);
        this.servicio = servicio;
        this.codigoHttp = codigoHttp;
    }

    public IntegracionException(String servicio, int codigoHttp, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.servicio = servicio;
        this.codigoHttp = codigoHttp;
    }

    public String getServicio() {
        return servicio;
    }

    public int getCodigoHttp() {
        return codigoHttp;
    }
}
