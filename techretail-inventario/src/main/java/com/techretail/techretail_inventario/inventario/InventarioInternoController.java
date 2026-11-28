package com.techretail.techretail_inventario.inventario;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reserva, confirmacion y liberacion de stock para el orquestador (S17, S18).
 *
 * <p>Vive bajo {@code /internal/**}: {@code ServiceKeyFilter} exige
 * {@code X-Service-Key} y el gateway no enruta el prefijo. Un JWT de CLIENTE
 * no sirve para estas llamadas (D3).</p>
 */
@RestController
@RequestMapping("/internal/inventario")
public class InventarioInternoController {

    private final InventarioService inventarioService;

    public InventarioInternoController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponse reservar(@Valid @RequestBody ReservaRequest peticion) {
        return inventarioService.reservar(peticion);
    }

    @PostMapping("/reservas/{id}/confirmar")
    public ReservaResponse confirmar(@PathVariable Long id) {
        return inventarioService.confirmar(id);
    }

    @PostMapping("/reservas/{id}/liberar")
    public ReservaResponse liberar(@PathVariable Long id) {
        return inventarioService.liberar(id);
    }
}
