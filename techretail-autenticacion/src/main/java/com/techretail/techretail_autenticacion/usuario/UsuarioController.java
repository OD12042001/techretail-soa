package com.techretail.techretail_autenticacion.usuario;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestion minima de usuarios y roles (D13).
 *
 * <p>Vive bajo {@code /api/usuarios/**}, fuera del prefijo publico
 * {@code /api/auth/**}. La cadena de seguridad y {@code @PreAuthorize} exigen
 * ADMIN: un EMPLEADO o CLIENTE autenticado recibe {@code 403}.</p>
 */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @PutMapping("/{id}/rol")
    public UsuarioResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRolRequest peticion) {
        return usuarioService.cambiarRol(id, peticion.rol());
    }
}
