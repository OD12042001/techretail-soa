package com.techretail.techretail_inventario.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Exige la cabecera {@code X-Service-Key} en las rutas {@code /internal/**}
 * (D3).
 *
 * <p>Las llamadas servicio-a-servicio no reutilizan el JWT de un CLIENTE: usan
 * una clave compartida entre servicios. La comparacion es en tiempo constante
 * para no filtrar la clave por diferencias de tiempo. Un valor ausente o
 * distinto termina en {@code 401} JSON antes de llegar al controlador.</p>
 */
public class ServiceKeyFilter extends OncePerRequestFilter {

    public static final String CABECERA = "X-Service-Key";

    private final byte[] claveEsperada;

    public ServiceKeyFilter(String serviceKey) {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException("techretail.internal.service-key no puede estar vacia");
        }
        this.claveEsperada = serviceKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String recibida = request.getHeader(CABECERA);
        if (recibida == null
                || !MessageDigest.isEqual(recibida.getBytes(StandardCharsets.UTF_8), claveEsperada)) {
            ApiErrorWriter.escribir(response, HttpStatus.UNAUTHORIZED, "X-Service-Key ausente o invalida");
            return;
        }

        chain.doFilter(request, response);
    }
}
