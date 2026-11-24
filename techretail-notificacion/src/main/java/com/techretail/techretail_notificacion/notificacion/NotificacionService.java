package com.techretail.techretail_notificacion.notificacion;

import com.techretail.techretail_notificacion.eventos.EventoEnvelope;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de notificaciones (S38–S40).
 *
 * <p><b>Idempotencia.</b> Cada evento trae un {@code eventId}. Si ya existe una
 * notificacion con ese identificador, el evento se ignora sin lanzar
 * excepcion, de modo que un reenvio de RabbitMQ no termina en la DLQ. El
 * indice unico de {@code evento_id} cubre la carrera entre dos entregas
 * simultaneas.</p>
 */
@Service
public class NotificacionService {

    private final NotificacionRepository notificaciones;

    public NotificacionService(NotificacionRepository notificaciones) {
        this.notificaciones = notificaciones;
    }

    /**
     * Persiste la notificacion derivada del evento.
     *
     * @return {@code true} si se creo; {@code false} si el evento ya habia sido
     *         procesado (idempotencia).
     */
    public boolean registrar(EventoEnvelope evento) {
        validarSobre(evento);
        if (notificaciones.existsByEventoId(evento.eventId())) {
            return false;
        }

        Notificacion notificacion = crear(evento);
        try {
            // saveAndFlush corre en su propia transaccion: si el indice unico
            // rechaza una entrega simultanea, no queda un contexto marcado
            // como rollback-only.
            notificaciones.saveAndFlush(notificacion);
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> listar(Long idCliente, boolean privilegiado) {
        List<Notificacion> encontradas = privilegiado
                ? notificaciones.findAllByOrderByIdDesc()
                : notificaciones.findByIdClienteOrderByIdDesc(requerirCliente(idCliente));
        return encontradas.stream().map(NotificacionService::aResponse).toList();
    }

    @Transactional(readOnly = true)
    public NotificacionResponse consultar(Long id, Long idCliente, boolean privilegiado) {
        Notificacion notificacion = notificaciones.findById(id)
                .orElseThrow(() -> new NotificacionNoEncontradaException(id));

        if (!privilegiado) {
            Long cliente = requerirCliente(idCliente);
            if (!cliente.equals(notificacion.getIdCliente())) {
                throw new AccesoDenegadoException("La notificacion pertenece a otro cliente");
            }
        }
        return aResponse(notificacion);
    }

    private static Long requerirCliente(Long idCliente) {
        if (idCliente == null) {
            throw new AccesoDenegadoException("El token no identifica un cliente de negocio");
        }
        return idCliente;
    }

    private static void validarSobre(EventoEnvelope evento) {
        if (evento == null) {
            throw new EventoInvalidoException("El evento es obligatorio");
        }
        if (esBlanco(evento.eventId()) || evento.eventId().length() > 120) {
            throw new EventoInvalidoException("El eventId es obligatorio y no puede superar 120 caracteres");
        }
        if (esBlanco(evento.tipo()) || evento.tipo().length() > 50) {
            throw new EventoInvalidoException("El tipo es obligatorio y no puede superar 50 caracteres");
        }
        if (evento.version() < 1) {
            throw new EventoInvalidoException("La version del evento debe ser mayor o igual a 1");
        }
        if (esBlanco(evento.timestamp())) {
            throw new EventoInvalidoException("El timestamp es obligatorio");
        }
        if (evento.payload() == null) {
            throw new EventoInvalidoException("El payload es obligatorio");
        }
    }

    private static Notificacion crear(EventoEnvelope evento) {
        return switch (evento.tipo()) {
            case "pedido.confirmado" -> pedidoConfirmado(evento);
            case "pago.aprobado" -> pagoAprobado(evento);
            case "stock.bajo" -> stockBajo(evento);
            default -> throw new EventoInvalidoException("Tipo de evento no soportado: " + evento.tipo());
        };
    }

    private static Notificacion pedidoConfirmado(EventoEnvelope evento) {
        Map<String, Object> payload = payload(evento);
        Long idPedido = idObligatorio(payload, "idPedido");
        Long idCliente = idOpcional(payload, "idCliente");
        BigDecimal total = decimalObligatorio(payload, "total");
        String estado = textoObligatorio(payload, "estado");

        Notificacion notificacion = base(evento, idCliente, idPedido);
        notificacion.setDestinatario(idCliente == null ? "pedido:" + idPedido : "cliente:" + idCliente);
        notificacion.setMensaje("Pedido " + idPedido + " " + estado.toLowerCase(Locale.ROOT)
                + " por un total de " + total + ".");
        return notificacion;
    }

    private static Notificacion pagoAprobado(EventoEnvelope evento) {
        Map<String, Object> payload = payload(evento);
        Long idPedido = idObligatorio(payload, "idPedido");
        Long idCliente = idOpcional(payload, "idCliente");
        BigDecimal monto = decimalObligatorio(payload, "monto");
        String referencia = textoObligatorio(payload, "referencia");

        Notificacion notificacion = base(evento, idCliente, idPedido);
        notificacion.setDestinatario(idCliente == null ? "pedido:" + idPedido : "cliente:" + idCliente);
        notificacion.setMensaje("Pago " + referencia + " aprobado para el pedido " + idPedido
                + " por " + monto + ".");
        return notificacion;
    }

    private static Notificacion stockBajo(EventoEnvelope evento) {
        Map<String, Object> payload = payload(evento);
        Long idProducto = idObligatorio(payload, "idProducto");
        Long idTienda = idObligatorio(payload, "idTienda");
        int stockActual = enteroObligatorio(payload, "stockActual");
        int stockMinimo = enteroObligatorio(payload, "stockMinimo");

        Notificacion notificacion = base(evento, null, null);
        notificacion.setDestinatario("inventario:producto-" + idProducto + "-tienda-" + idTienda);
        notificacion.setMensaje("Stock bajo para el producto " + idProducto + " en la tienda "
                + idTienda + ": disponible " + stockActual + ", minimo " + stockMinimo + ".");
        return notificacion;
    }

    private static Notificacion base(EventoEnvelope evento, Long idCliente, Long idPedido) {
        Notificacion notificacion = new Notificacion();
        notificacion.setEventoId(evento.eventId());
        notificacion.setTipoEvento(evento.tipo());
        notificacion.setCanal(Notificacion.CANAL_EVENTO);
        notificacion.setEstado(Notificacion.ESTADO_ENVIADO);
        notificacion.setFechaEnvio(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        notificacion.setIdCliente(idCliente);
        notificacion.setIdPedido(idPedido);
        return notificacion;
    }

    private static Map<String, Object> payload(EventoEnvelope evento) {
        if (evento.payload() instanceof Map<?, ?> mapa) {
            Map<String, Object> resultado = new LinkedHashMap<>();
            mapa.forEach((clave, valor) -> resultado.put(String.valueOf(clave), valor));
            return resultado;
        }
        throw new EventoInvalidoException("El payload del evento debe ser un objeto JSON");
    }

    private static Long idObligatorio(Map<String, Object> payload, String campo) {
        Long valor = idOpcional(payload, campo);
        if (valor == null) {
            throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
        }
        return valor;
    }

    private static Long idOpcional(Map<String, Object> payload, String campo) {
        Object valor = payload.get(campo);
        if (valor == null) {
            return null;
        }
        if (valor instanceof Number numero) {
            return numero.longValue();
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                return Long.parseLong(texto.trim());
            } catch (NumberFormatException ex) {
                throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
            }
        }
        throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
    }

    private static int enteroObligatorio(Map<String, Object> payload, String campo) {
        Object valor = payload.get(campo);
        if (valor instanceof Number numero) {
            return numero.intValue();
        }
        if (valor instanceof String texto && !texto.isBlank()) {
            try {
                return Integer.parseInt(texto.trim());
            } catch (NumberFormatException ex) {
                throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
            }
        }
        throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
    }

    private static BigDecimal decimalObligatorio(Map<String, Object> payload, String campo) {
        Object valor = payload.get(campo);
        if (valor == null) {
            throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
        }
        try {
            return new BigDecimal(valor.toString());
        } catch (NumberFormatException ex) {
            throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
        }
    }

    private static String textoObligatorio(Map<String, Object> payload, String campo) {
        Object valor = payload.get(campo);
        if (valor == null || valor.toString().isBlank()) {
            throw new EventoInvalidoException("El payload no contiene un " + campo + " valido");
        }
        return valor.toString();
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private static NotificacionResponse aResponse(Notificacion notificacion) {
        return new NotificacionResponse(
                notificacion.getId(),
                notificacion.getTipoEvento(),
                notificacion.getCanal(),
                notificacion.getMensaje(),
                notificacion.getEstado(),
                notificacion.getFechaEnvio(),
                notificacion.getIdPedido());
    }
}
