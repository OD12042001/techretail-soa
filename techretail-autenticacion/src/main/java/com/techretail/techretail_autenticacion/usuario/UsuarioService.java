package com.techretail.techretail_autenticacion.usuario;

import com.techretail.techretail_autenticacion.auth.SolicitudInvalidaException;
import com.techretail.techretail_autenticacion.security.Rol;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion minima de usuarios y roles (D13).
 *
 * <p>El rol se valida contra el catalogo {@link Rol} y se persiste por nombre
 * en la tabla {@code roles}. Un valor fuera del catalogo es un {@code 400}, no
 * un {@code 500} de integridad.</p>
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles) {
        this.usuarios = usuarios;
        this.roles = roles;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(UsuarioService::aResponse)
                .toList();
    }

    @Transactional
    public UsuarioResponse cambiarRol(Long id, String rolSolicitado) {
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new UsuarioNoEncontradoException(id));

        Rol rol = Rol.desde(rolSolicitado)
                .orElseThrow(() -> new SolicitudInvalidaException(
                        "rol fuera del catalogo: " + rolSolicitado));

        RolEntidad entidad = roles.findByNombre(rol.name())
                .orElseThrow(() -> new IllegalStateException(
                        "Falta el rol " + rol.name() + " en la tabla roles de db_autenticacion"));

        usuario.setRol(entidad);
        return aResponse(usuarios.save(usuario));
    }

    private static UsuarioResponse aResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsuario(),
                usuario.getNombre(),
                usuario.getRol() == null ? null : usuario.getRol().getNombre(),
                usuario.getEstado(),
                usuario.getIdCliente());
    }
}
