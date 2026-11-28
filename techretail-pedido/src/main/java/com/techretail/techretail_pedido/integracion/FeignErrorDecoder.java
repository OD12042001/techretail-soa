package com.techretail.techretail_pedido.integracion;

import feign.Response;
import feign.codec.ErrorDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Traduce respuestas HTTP de error de OpenFeign a {@link IntegracionException}
 * conservando el estado HTTP y un resumen del cuerpo remoto.
 */
public class FeignErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String methodKey, Response response) {
        String servicio = methodKey != null && methodKey.contains("#")
                ? methodKey.substring(0, methodKey.indexOf('#'))
                : "remoto";
        String detalle = leerCuerpo(response);
        String mensaje = detalle.isBlank()
                ? "Respuesta HTTP " + response.status() + " desde " + servicio
                : detalle;
        return new IntegracionException(servicio, response.status(), mensaje);
    }

    private static String leerCuerpo(Response response) {
        if (response == null || response.body() == null) {
            return "";
        }
        try (InputStream stream = response.body().asInputStream()) {
            byte[] bytes = stream.readNBytes(2048);
            return new String(bytes, StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            return "";
        }
    }
}
