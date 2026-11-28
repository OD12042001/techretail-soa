package com.techretail.techretail_inventario.inventario;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de negocio del inventario (S16, S19): alta, consulta, ajuste y
 * alertas. La cadena exige ADMIN o EMPLEADO.
 */
@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventarioResponse crear(@Valid @RequestBody InventarioRequest peticion) {
        return inventarioService.crear(peticion);
    }

    @GetMapping("/{idProducto}/{idTienda}")
    public InventarioResponse consultar(@PathVariable Long idProducto, @PathVariable Long idTienda) {
        return inventarioService.consultar(idProducto, idTienda);
    }

    @PutMapping("/{idProducto}/{idTienda}")
    public InventarioResponse ajustar(@PathVariable Long idProducto, @PathVariable Long idTienda,
            @Valid @RequestBody AjusteStockRequest peticion) {
        return inventarioService.ajustar(idProducto, idTienda, peticion);
    }

    @GetMapping("/alertas")
    public List<AlertaResponse> alertas() {
        return inventarioService.listarAlertas();
    }
}
