package com.techretail.techretail_notificacion.notificacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techretail.techretail_notificacion.TokensDePrueba;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * API de consulta y propiedad de las notificaciones (S40).
 *
 * <p>ADMIN y EMPLEADO ven todo; un CLIENTE solo sus filas. La pertenencia se
 * toma del claim {@code idCliente} del JWT, nunca de un parametro.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificacionControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificacionRepository repository;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    private Notificacion propia;
    private Notificacion ajena;
    private Notificacion alerta;

    @BeforeEach
    void sembrar() {
        repository.deleteAll();
        propia = guardar("evt-propia", "pago.aprobado", 42L, 1001L);
        ajena = guardar("evt-ajena", "pedido.confirmado", 99L, 1002L);
        alerta = guardar("evt-alerta", "stock.bajo", null, null);
    }

    @Test
    void elAdminVeTodasLasNotificaciones() throws Exception {
        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void elEmpleadoVeTodasLasNotificaciones() throws Exception {
        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void elClienteVeSoloSusNotificaciones() throws Exception {
        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", 42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(propia.getId()))
                .andExpect(jsonPath("$[0].idPedido").value(1001));
    }

    @Test
    void unClienteSinIdClienteNoPuedeListar() throws Exception {
        mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void elPropietarioPuedeLeerSuNotificacion() throws Exception {
        mockMvc.perform(get("/api/notificaciones/{id}", propia.getId())
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", 42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(propia.getId()))
                .andExpect(jsonPath("$.tipoEvento").value("pago.aprobado"));
    }

    @Test
    void unClienteNoPuedeLeerUnaNotificacionAjena() throws Exception {
        mockMvc.perform(get("/api/notificaciones/{id}", ajena.getId())
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", 42L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void elAdminPuedeLeerCualquierNotificacion() throws Exception {
        mockMvc.perform(get("/api/notificaciones/{id}", ajena.getId())
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ajena.getId()));
    }

    @Test
    void unaNotificacionInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/notificaciones/{id}", 999_999L)
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/notificaciones"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unIdentificadorNoNumericoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/notificaciones/abc")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void laListaNoExponeElIdentificadorInternoDelCliente() throws Exception {
        String cuerpo = mockMvc.perform(get("/api/notificaciones")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andReturn().getResponse().getContentAsString();
        assertThat(cuerpo).doesNotContain("idCliente").doesNotContain("eventoId").doesNotContain("destinatario");
    }

    private Notificacion guardar(String eventoId, String tipo, Long idCliente, Long idPedido) {
        Notificacion notificacion = new Notificacion();
        notificacion.setEventoId(eventoId);
        notificacion.setTipoEvento(tipo);
        notificacion.setCanal(Notificacion.CANAL_EVENTO);
        notificacion.setEstado(Notificacion.ESTADO_ENVIADO);
        notificacion.setMensaje("Notificacion de prueba " + eventoId);
        notificacion.setDestinatario("prueba");
        notificacion.setFechaEnvio(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        notificacion.setIdCliente(idCliente);
        notificacion.setIdPedido(idPedido);
        return repository.save(notificacion);
    }

    private String token(String rol, Long idCliente) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 1, idCliente);
    }
}
