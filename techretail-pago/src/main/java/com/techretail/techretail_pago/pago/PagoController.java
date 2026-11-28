package com.techretail.techretail_pago.pago;

import com.techretail.techretail_pago.seguridad.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de negocio del pago (D5, D6).
 *
 * <p>La cadena exige ADMIN o CLIENTE. Un CLIENTE opera solo sobre sus pagos
 * usando el claim {@code idCliente} que el filtro JWT deja como atributo de la
 * peticion; un ADMIN no queda atado a ese claim.</p>
 */
@RestController
@RequestMapping("/api/pagos")
public class PagoController {

    private static final String CABECERA_IDEMPOTENCIA = "Idempotency-Key";

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    /**
     * Registra un cobro. {@code 201} la primera vez; {@code 200} si la clave de
     * idempotencia (o el pedido ya aprobado) devuelve un pago existente.
     */
    @PostMapping
    public ResponseEntity<PagoResponse> registrar(
            @Valid @RequestBody PagoRequest peticion,
            @RequestHeader(name = CABECERA_IDEMPOTENCIA, required = false) String claveIdempotencia,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {

        boolean esAdmin = esAdmin(autenticacion);
        if (!esAdmin && idCliente == null) {
            throw new AccesoDenegadoException("El token no identifica un cliente de negocio");
        }

        PagoService.Registro registro = pagoService.registrar(
                peticion, esAdmin ? null : idCliente, claveIdempotencia);
        HttpStatus estado = registro.existente() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(estado).body(registro.pago());
    }

    @GetMapping("/{id}")
    public PagoResponse consultar(
            @PathVariable Long id,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return pagoService.consultar(id, idCliente, esAdmin(autenticacion));
    }

    /** Todos los intentos de cobro de un pedido, del mas antiguo al mas nuevo. */
    @GetMapping("/pedido/{idPedido}")
    public List<PagoResponse> consultarPorPedido(
            @PathVariable Long idPedido,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return pagoService.consultarPorPedido(idPedido, idCliente, esAdmin(autenticacion));
    }

    private static boolean esAdmin(Authentication autenticacion) {
        return autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_ADMIN".equals(autoridad.getAuthority()));
    }
}
