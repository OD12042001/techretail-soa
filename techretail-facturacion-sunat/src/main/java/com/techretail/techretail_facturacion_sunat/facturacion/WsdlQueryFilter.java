package com.techretail.techretail_facturacion_sunat.facturacion;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Atiende {@code GET /ws/facturacion?wsdl} reenviando a la definicion WSDL que
 * Spring-WS publica en {@code /ws/facturacion.wsdl}.
 *
 * <p>Spring-WS resuelve el WSDL por sufijo {@code .wsdl}; el contrato congelado
 * documenta ademas la forma {@code ?wsdl}, habitual en los clientes SOAP. Este
 * filtro mantiene ambas rutas sin duplicar la definicion.</p>
 */
public class WsdlQueryFilter extends OncePerRequestFilter {

    static final String RUTA = "/ws/facturacion";
    static final String RUTA_WSDL = "/ws/facturacion.wsdl";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !RUTA.equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (request.getParameter("wsdl") == null && request.getParameter("WSDL") == null) {
            chain.doFilter(request, response);
            return;
        }
        request.getRequestDispatcher(RUTA_WSDL).forward(request, response);
    }
}
