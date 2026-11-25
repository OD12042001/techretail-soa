package com.techretail.techretail_gateway.registro;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints locales del catalogo UDDI en el Gateway (D10, P6).
 *
 * <p>Lectura publica ({@code find}) y escritura restringida a {@code ADMIN} o
 * {@code X-Service-Key} ({@code publish}). Ninguna ruta proxy intercepta
 * {@code /api/registro/**}.</p>
 */
@RestController
@RequestMapping("/api/registro/servicios")
public class ServicioRegistroController {

    private final ServicioRegistroService service;

    public ServicioRegistroController(ServicioRegistroService service) {
        this.service = service;
    }

    @GetMapping
    public List<ServicioRegistrado> listar() {
        return service.listar();
    }

    @GetMapping("/{nombre}")
    public ServicioRegistrado consultar(@PathVariable String nombre) {
        return service.consultarPorNombre(nombre);
    }

    @PostMapping
    public ResponseEntity<ServicioRegistrado> publicar(@Valid @RequestBody RegistroServicioRequest peticion) {
        ServicioRegistrado creado = service.publicar(peticion);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{nombre}")
    public ServicioRegistrado actualizar(
            @PathVariable String nombre,
            @Valid @RequestBody RegistroServicioRequest peticion) {
        return service.actualizar(nombre, peticion);
    }
}
