package com.techretail.techretail_autenticacion.usuario;

import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo de {@code PUT /api/usuarios/{id}/rol}. El catalogo se valida en el
 * servicio: un valor fuera de ADMIN/EMPLEADO/CLIENTE responde {@code 400}.
 */
public record CambioRolRequest(@NotBlank String rol) {
}
