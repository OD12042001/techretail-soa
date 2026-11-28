package com.techretail.techretail_notificacion.notificacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.techretail.techretail_notificacion.eventos.EventoEnvelope;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Pruebas de los consumidores sin broker (S38, S39).
 *
 * <p>Se invoca el listener directamente, igual que lo haria el contenedor de
 * Spring AMQP, para verificar la idempotencia y la traduccion del payload sin
 * necesitar Docker.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class NotificacionListenerTests {

    @Autowired
    private NotificacionListener listener;

    @Autowired
    private NotificacionService service;

    @Autowired
    private NotificacionRepository repository;

    @BeforeEach
    void limpiar() {
        repository.deleteAll();
    }

    @Test
    void unPedidoConfirmadoSePersisteConCorrelacion() {
        EventoEnvelope evento = sobre("evt-pedido-1", "pedido.confirmado", Map.of(
                "idPedido", 1001L,
                "idCliente", 42L,
                "total", new BigDecimal("7000.00"),
                "estado", "CONFIRMADO"));

        listener.consumirNotificacion(evento);

        assertThat(repository.count()).isEqualTo(1);
        Notificacion notificacion = repository.findAll().getFirst();
        assertThat(notificacion.getEventoId()).isEqualTo("evt-pedido-1");
        assertThat(notificacion.getTipoEvento()).isEqualTo("pedido.confirmado");
        assertThat(notificacion.getCanal()).isEqualTo("EVENTO");
        assertThat(notificacion.getEstado()).isEqualTo("ENVIADO");
        assertThat(notificacion.getIdCliente()).isEqualTo(42L);
        assertThat(notificacion.getIdPedido()).isEqualTo(1001L);
        assertThat(notificacion.getDestinatario()).isEqualTo("cliente:42");
        assertThat(notificacion.getMensaje()).contains("1001").contains("7000");
        assertThat(notificacion.getFechaEnvio()).isNotNull();
    }

    @Test
    void unPagoAprobadoSePersisteConCorrelacion() {
        EventoEnvelope evento = sobre("evt-pago-1", "pago.aprobado", Map.of(
                "idPedido", 1001L,
                "idCliente", 42L,
                "monto", new BigDecimal("7000.00"),
                "referencia", "PAGO-1",
                "estado", "APROBADO"));

        listener.consumirNotificacion(evento);

        Notificacion notificacion = repository.findAll().getFirst();
        assertThat(notificacion.getTipoEvento()).isEqualTo("pago.aprobado");
        assertThat(notificacion.getIdCliente()).isEqualTo(42L);
        assertThat(notificacion.getIdPedido()).isEqualTo(1001L);
        assertThat(notificacion.getMensaje()).contains("PAGO-1").contains("7000");
    }

    @Test
    void unaAlertaDeStockBajoSePersisteSinCliente() {
        EventoEnvelope evento = sobre("evt-stock-1", "stock.bajo", Map.of(
                "idProducto", 7L,
                "idTienda", 3L,
                "stockActual", 2,
                "stockMinimo", 10));

        listener.consumirAlerta(evento);

        Notificacion notificacion = repository.findAll().getFirst();
        assertThat(notificacion.getTipoEvento()).isEqualTo("stock.bajo");
        assertThat(notificacion.getIdCliente()).isNull();
        assertThat(notificacion.getIdPedido()).isNull();
        assertThat(notificacion.getDestinatario()).isEqualTo("inventario:producto-7-tienda-3");
        assertThat(notificacion.getMensaje()).contains("producto 7").contains("disponible 2");
    }

    @Test
    void unEventoDuplicadoSeIgnoraSinLanzarExcepcion() {
        EventoEnvelope evento = sobre("evt-duplicado", "pedido.confirmado", Map.of(
                "idPedido", 1001L,
                "idCliente", 42L,
                "total", new BigDecimal("7000.00"),
                "estado", "CONFIRMADO"));

        listener.consumirNotificacion(evento);
        listener.consumirNotificacion(evento);

        assertThat(repository.count()).isEqualTo(1);
        assertThat(service.registrar(evento)).isFalse();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void unPayloadIncompletoSeRechazaYNoPersisteNada() {
        EventoEnvelope evento = sobre("evt-invalido", "pedido.confirmado", Map.of(
                "idPedido", 1001L));

        assertThatThrownBy(() -> listener.consumirNotificacion(evento))
                .isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("total");
        assertThat(repository.count()).isZero();
    }

    @Test
    void unTipoDeEventoNoSoportadoSeRechaza() {
        EventoEnvelope evento = sobre("evt-desconocido", "pedido.cancelado", Map.of(
                "idPedido", 1001L));

        assertThatThrownBy(() -> listener.consumirNotificacion(evento))
                .isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("no soportado");
        assertThat(repository.count()).isZero();
    }

    @Test
    void unSobreSinEventIdSeRechaza() {
        EventoEnvelope evento = new EventoEnvelope(" ", "pedido.confirmado", 1,
                "2026-11-23T10:00:00-05:00", Map.of("idPedido", 1L));

        assertThatThrownBy(() -> listener.consumirNotificacion(evento))
                .isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("eventId");
        assertThat(repository.count()).isZero();
    }

    private static EventoEnvelope sobre(String eventId, String tipo, Map<String, Object> payload) {
        return new EventoEnvelope(eventId, tipo, 1, "2026-11-23T10:00:00-05:00", payload);
    }
}
