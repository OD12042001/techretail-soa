package com.techretail.techretail_cliente.cliente;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lectura servicio-a-servicio de clientes (S15).
 *
 * <p>Vive bajo {@code /internal/**}: {@code ServiceKeyFilter} exige
 * {@code X-Service-Key} y el gateway no enruta el prefijo. No se reutiliza un
 * JWT de CLIENTE para estas llamadas (D3).</p>
 */
@RestController
@RequestMapping("/internal/clientes")
public class ClienteInternoController {

    private final ClienteService clientes;

    public ClienteInternoController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping("/{id}")
    public ClienteResponse obtener(@PathVariable Long id) {
        return clientes.obtener(id);
    }
}
