package com.techretail.techretail_facturacion_sunat.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Doble puerta de entrada al servicio de facturacion (D3, D9).
 *
 * <ul>
 *   <li>{@code /internal/**}: exige {@code X-Service-Key}; no hay portador
 *       humano y el gateway no enruta el prefijo.</li>
 *   <li>{@code /ws/**}: acepta un JWT de ADMIN/EMPLEADO o, si viene la cabecera
 *       {@code X-Service-Key}, autentica como servicio interno con
 *       {@code ROLE_SERVICIO}. Asi Pedido puede emitir facturas en P5 sin
 *       reutilizar el JWT de un CLIENTE.</li>
 * </ul>
 *
 * <p>La comparacion de la clave es en tiempo constante y una clave invalida
 * termina en {@code 401} JSON antes de llegar al endpoint SOAP.</p>
 */
public class ServiceKeyFilter extends OncePerRequestFilter {

    public static final String CABECERA = "X-Service-Key";
    public static final String AUTORIDAD_SERVICIO = "ROLE_SERVICIO";

    private final byte[] claveEsperada;

    public ServiceKeyFilter(String serviceKey) {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException("techretail.internal.service-key no puede estar vacia");
        }
        this.claveEsperada = serviceKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        return !ruta.startsWith("/internal/") && !ruta.startsWith("/ws/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String ruta = request.getRequestURI();
        String recibida = request.getHeader(CABECERA);

        if (ruta.startsWith("/internal/")) {
            if (!esValida(recibida)) {
                ApiErrorWriter.escribir(response, HttpStatus.UNAUTHORIZED, "X-Service-Key ausente o invalida");
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // /ws/**: sin cabecera sigue el camino JWT; con cabecera debe ser valida.
        if (recibida == null) {
            chain.doFilter(request, response);
            return;
        }
        if (!esValida(recibida)) {
            ApiErrorWriter.escribir(response, HttpStatus.UNAUTHORIZED, "X-Service-Key ausente o invalida");
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null
                || SecurityContextHolder.getContext().getAuthentication()
                        instanceof AnonymousAuthenticationToken) {
            var autenticacion = new UsernamePasswordAuthenticationToken(
                    "servicio-interno", null, List.of(new SimpleGrantedAuthority(AUTORIDAD_SERVICIO)));
            autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(autenticacion);
        }
        chain.doFilter(request, response);
    }

    private boolean esValida(String recibida) {
        return recibida != null
                && MessageDigest.isEqual(recibida.getBytes(StandardCharsets.UTF_8), claveEsperada);
    }
}
