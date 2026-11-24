package com.techretail.techretail_notificacion.notificacion;

import com.techretail.techretail_notificacion.seguridad.JwtAuthenticationFilter;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST de consulta de notificaciones (S40).
 *
 * <p>ADMIN y EMPLEADO ven todas; un CLIENTE ve solo las suyas comparando el
 * claim {@code idCliente}. La cadena de seguridad exige autenticacion para
 * todo {@code /api/notificaciones/**}.</p>
 */
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @GetMapping
    public List<NotificacionResponse> listar(
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return notificacionService.listar(idCliente, esPrivilegiado(autenticacion));
    }

    @GetMapping("/{id}")
    public NotificacionResponse consultar(
            @PathVariable Long id,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return notificacionService.consultar(id, idCliente, esPrivilegiado(autenticacion));
    }

    private static boolean esPrivilegiado(Authentication autenticacion) {
        if (autenticacion == null) {
            return false;
        }
        return autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_ADMIN".equals(autoridad.getAuthority())
                        || "ROLE_EMPLEADO".equals(autoridad.getAuthority()));
    }
}
