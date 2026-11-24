package com.techretail.techretail_pedido.pedido;

import com.techretail.techretail_pedido.seguridad.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST del servicio orquestador de pedidos (D2, D4, D5, D11, P5).
 */
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private static final String CABECERA_IDEMPOTENCIA = "Idempotency-Key";

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> crear(
            @Valid @RequestBody CrearPedidoRequest peticion,
            @RequestHeader(name = CABECERA_IDEMPOTENCIA, required = false) String claveIdempotencia,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {

        PedidoService.ResultadoCreacion resultado = pedidoService.crearPedido(
                peticion,
                claveIdempotencia,
                idCliente,
                esPrivilegiado(autenticacion));
        HttpStatus estado = resultado.existente() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(estado).body(resultado.pedido());
    }

    @GetMapping
    public List<PedidoResponse> listar(
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return pedidoService.listar(idCliente, esPrivilegiado(autenticacion));
    }

    @GetMapping("/{id}")
    public PedidoResponse consultar(
            @PathVariable Long id,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return pedidoService.consultar(id, idCliente, esPrivilegiado(autenticacion));
    }

    @PostMapping("/{id}/devolucion")
    public PedidoResponse devolver(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) DevolucionRequest peticion,
            Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        return pedidoService.registrarDevolucion(
                id,
                peticion,
                idCliente,
                esPrivilegiado(autenticacion));
    }

    @PutMapping("/{id}/estado")
    public PedidoResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoPedidoRequest peticion,
            Authentication autenticacion) {
        if (!esPrivilegiado(autenticacion)) {
            throw new PedidoNegocioException(
                    HttpStatus.FORBIDDEN,
                    "Solo ADMIN o EMPLEADO pueden actualizar el estado administrativo");
        }
        return pedidoService.cambiarEstado(id, peticion);
    }

    private static boolean esPrivilegiado(Authentication autenticacion) {
        return autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(autoridad ->
                        "ROLE_ADMIN".equals(autoridad.getAuthority())
                                || "ROLE_EMPLEADO".equals(autoridad.getAuthority()));
    }
}
