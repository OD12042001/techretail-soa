package com.techretail.techretail_cliente.cliente;

import com.techretail.techretail_cliente.error.AccesoDenegadoException;
import com.techretail.techretail_cliente.seguridad.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints publicos de clientes (S13, S14).
 *
 * <p>La cadena exige ADMIN/EMPLEADO para el listado y las escrituras. La
 * lectura por id tambien acepta al propio CLIENTE: se compara el claim
 * {@code idCliente} que el filtro JWT deja como atributo de la peticion. Un
 * CLIENTE sin ese claim, o con uno distinto, recibe {@code 403}.</p>
 */
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    public List<ClienteResponse> listar() {
        return clientes.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest peticion) {
        return clientes.crear(peticion);
    }

    @GetMapping("/{id}")
    public ClienteResponse obtener(@PathVariable Long id, Authentication autenticacion,
            @RequestAttribute(name = JwtAuthenticationFilter.ATRIBUTO_ID_CLIENTE, required = false) Long idCliente) {
        if (!puedeGestionar(autenticacion) && (idCliente == null || !idCliente.equals(id))) {
            throw new AccesoDenegadoException("Un CLIENTE solo puede consultar su propio registro");
        }
        return clientes.obtener(id);
    }

    @PutMapping("/{id}")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest peticion) {
        return clientes.actualizar(id, peticion);
    }

    private static boolean puedeGestionar(Authentication autenticacion) {
        if (autenticacion == null) {
            return false;
        }
        return autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(autoridad -> "ROLE_ADMIN".equals(autoridad) || "ROLE_EMPLEADO".equals(autoridad));
    }
}
