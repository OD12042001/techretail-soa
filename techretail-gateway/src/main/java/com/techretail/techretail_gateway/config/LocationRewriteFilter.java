package com.techretail.techretail_gateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.net.URI;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.cloud.gateway.server.mvc.config.GatewayMvcProperties;
import org.springframework.cloud.gateway.server.mvc.config.RouteProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reescribe la cabecera {@code Location} de respuestas proxeadas para sustituir
 * el origen interno del microservicio (p. ej. {@code http://localhost:8082})
 * por el origen publico del Gateway ({@code http://localhost:8090}).
 *
 * <p>Intercepta {@code setHeader}, {@code addHeader} y {@code sendRedirect}
 * antes de que el contenedor servlet haga commit de la respuesta.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LocationRewriteFilter extends OncePerRequestFilter {

    private final GatewayMvcProperties gatewayProperties;

    public LocationRewriteFilter(GatewayMvcProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String origenGateway = construirOrigenGateway(request);
        Set<OrigenNormalizado> origenesInternos = extraerOrigenesInternos();

        HttpServletResponseWrapper respuestaEnvuelta = new HttpServletResponseWrapper(response) {
            @Override
            public void setHeader(String name, String value) {
                super.setHeader(name, siEsLocationReescribir(name, value, origenGateway, origenesInternos));
            }

            @Override
            public void addHeader(String name, String value) {
                super.addHeader(name, siEsLocationReescribir(name, value, origenGateway, origenesInternos));
            }

            @Override
            public void sendRedirect(String location) throws IOException {
                super.sendRedirect(reescribirLocation(location, origenGateway, origenesInternos));
            }
        };

        filterChain.doFilter(request, respuestaEnvuelta);
    }

    static String siEsLocationReescribir(
            String nombreCabecera,
            String valor,
            String origenGateway,
            Set<OrigenNormalizado> origenesInternos) {
        if (valor == null || nombreCabecera == null || !HttpHeaders.LOCATION.equalsIgnoreCase(nombreCabecera)) {
            return valor;
        }
        return reescribirLocation(valor, origenGateway, origenesInternos);
    }

    static String reescribirLocation(
            String location,
            String origenGateway,
            Set<OrigenNormalizado> origenesInternos) {
        if (location == null || location.isBlank() || origenesInternos.isEmpty()) {
            return location;
        }
        final URI uri;
        try {
            uri = URI.create(location.trim());
        } catch (IllegalArgumentException ex) {
            return location;
        }
        if (!uri.isAbsolute() || uri.getHost() == null) {
            return location;
        }
        String esquema = uri.getScheme().toLowerCase(Locale.ROOT);
        if (!"http".equals(esquema) && !"https".equals(esquema)) {
            return location;
        }

        OrigenNormalizado candidato = OrigenNormalizado.desde(uri);
        if (!coincideConInterno(candidato, origenesInternos)) {
            return location;
        }

        String ruta = uri.getRawPath() != null ? uri.getRawPath() : "";
        if (ruta.startsWith("/internal/") || "/internal".equals(ruta)) {
            return location;
        }

        StringBuilder reescrita = new StringBuilder(origenGateway).append(ruta);
        if (uri.getRawQuery() != null) {
            reescrita.append('?').append(uri.getRawQuery());
        }
        if (uri.getRawFragment() != null) {
            reescrita.append('#').append(uri.getRawFragment());
        }
        return reescrita.toString();
    }

    private Set<OrigenNormalizado> extraerOrigenesInternos() {
        Set<OrigenNormalizado> resultado = new HashSet<>();
        if (gatewayProperties == null || gatewayProperties.getRoutes() == null) {
            return resultado;
        }
        for (RouteProperties ruta : gatewayProperties.getRoutes()) {
            URI uri = ruta.getUri();
            if (uri != null && uri.isAbsolute() && uri.getHost() != null) {
                resultado.add(OrigenNormalizado.desde(uri));
            }
        }
        return resultado;
    }

    private static boolean coincideConInterno(
            OrigenNormalizado candidato,
            Set<OrigenNormalizado> origenesInternos) {
        if (origenesInternos.contains(candidato)) {
            return true;
        }
        if (esLoopback(candidato.host())) {
            for (OrigenNormalizado interno : origenesInternos) {
                if (esLoopback(interno.host())
                        && interno.esquema().equals(candidato.esquema())
                        && interno.puerto() == candidato.puerto()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean esLoopback(String host) {
        return "localhost".equals(host) || "127.0.0.1".equals(host);
    }

    private static String construirOrigenGateway(HttpServletRequest request) {
        String esquema = request.getScheme().toLowerCase(Locale.ROOT);
        String host = request.getServerName();
        int puerto = request.getServerPort();
        boolean puertoPorDefecto = ("http".equals(esquema) && puerto == 80)
                || ("https".equals(esquema) && puerto == 443)
                || puerto <= 0;
        return puertoPorDefecto ? esquema + "://" + host : esquema + "://" + host + ":" + puerto;
    }

    record OrigenNormalizado(String esquema, String host, int puerto) {
        static OrigenNormalizado desde(URI uri) {
            String esquema = uri.getScheme().toLowerCase(Locale.ROOT);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            int puerto = uri.getPort();
            if (puerto < 0) {
                puerto = "https".equals(esquema) ? 443 : 80;
            }
            return new OrigenNormalizado(esquema, host, puerto);
        }
    }
}
