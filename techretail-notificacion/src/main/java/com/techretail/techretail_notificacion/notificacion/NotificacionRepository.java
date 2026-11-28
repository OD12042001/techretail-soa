package com.techretail.techretail_notificacion.notificacion;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a notificaciones; la idempotencia se apoya en {@code evento_id}. */
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    boolean existsByEventoId(String eventoId);

    List<Notificacion> findAllByOrderByIdDesc();

    List<Notificacion> findByIdClienteOrderByIdDesc(Long idCliente);
}
