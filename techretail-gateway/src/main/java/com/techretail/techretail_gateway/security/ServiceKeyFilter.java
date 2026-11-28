package com.techretail.techretail_gateway.security;

import com.techretail.techretail_gateway.audit.AuditContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autenticacion dual por {@code X-Service-Key} para el publish UDDI
 * ({@code /api/registro/**}) en el Gateway (D3, D10, P6).
 *
 * <p>Si el llamador no envia {@code X-Service-Key}, el filtro no interviene y
 * se aplica la validacion normal por JWT ({@code ADMIN}). Si envia la cabecera,
 * exige coincidencia en tiempo constante: valida autentica como
 * {@code ROLE_SERVICIO}; invalida o vacia responde {@code 401} JSON.</p>
 */
public class ServiceKeyFilter extends OncePerRequestFilter {

    public static final String CABECERA_SERVICE_KEY = "X-Service-Key";
    public static final String ROL_SERVICIO = "SERVICIO";

    private final byte[] claveEsperada;

    public ServiceKeyFilter(String serviceKey) {
        if (serviceKey == null || serviceKey.isBlank()) {
            throw new IllegalStateException("techretail.internal.service-key no puede estar vacia");
        }
        this.claveEsperada = serviceKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String ruta = request.getRequestURI();
        if (ruta == null
                || !ruta.startsWith("/api/registro")
                || HttpMethod.GET.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        List<String> valores = Collections.list(request.getHeaders(CABECERA_SERVICE_KEY));
        if (valores.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }
        if (valores.size() > 1) {
            rechazar(request, response, "cabecera X-Service-Key duplicada");
            return;
        }

        String recibido = valores.getFirst() == null ? "" : valores.getFirst().trim();
        if (recibido.isEmpty()
                || !MessageDigest.isEqual(claveEsperada, recibido.getBytes(StandardCharsets.UTF_8))) {
            rechazar(request, response, "X-Service-Key invalida");
            return;
        }

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "servicio-interno",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + ROL_SERVICIO)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        request.setAttribute(AuditContext.USUARIO, "servicio-interno");
        request.setAttribute(AuditContext.ROL, ROL_SERVICIO);
        filterChain.doFilter(request, response);
    }

    private static void rechazar(HttpServletRequest request, HttpServletResponse response, String motivo)
            throws IOException {
        SecurityContextHolder.clearContext();
        request.setAttribute(AuditContext.MOTIVO_RECHAZO, motivo);
        ApiErrorWriter.escribir(response, HttpStatus.UNAUTHORIZED, motivo);
    }
}
