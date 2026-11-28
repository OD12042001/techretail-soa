package com.techretail.techretail_pago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techretail.techretail_pago.pago.Pago;
import com.techretail.techretail_pago.pago.PagoAprobadoPublisher;
import com.techretail.techretail_pago.pago.PagoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Contrato de pago (D5, D6): simulador determinista, ultimos cuatro digitos,
 * idempotencia y propiedad.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PagoControllerTests {

    private static final String TARJETA_APROBADA = "4111111111110000";
    private static final String TARJETA_RECHAZADA = "4111111111110001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PagoRepository pagos;

    @Autowired
    private JdbcTemplate jdbc;

    /** Sin broker en la suite: el evento se prueba en su propio test unitario. */
    @MockitoBean
    private PagoAprobadoPublisher pagoAprobadoPublisher;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    @Value("${techretail.internal.service-key}")
    private String serviceKey;

    @BeforeEach
    void limpiar() {
        pagos.deleteAll();
    }

    // --- Simulador determinista -------------------------------------------

    @Test
    void unaTarjetaTerminadaEn0000SeAprueba() throws Exception {
        registrar(pago(1001L, "7000.00", TARJETA_APROBADA), null, tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPedido").value(1001))
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.ultimos4").value("0000"))
                .andExpect(jsonPath("$.referencia").value(org.hamcrest.Matchers.startsWith("PAGO-")))
                .andExpect(jsonPath("$.monto").value(7000.00))
                .andExpect(jsonPath("$.fechaPago").isNotEmpty());
    }

    @Test
    void unaTarjetaTerminadaEn0001SeRechaza() throws Exception {
        registrar(pago(1002L, "150.50", TARJETA_RECHAZADA), null, tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.ultimos4").value("0001"));
    }

    @Test
    void cualquierOtraTerminacionSeAprueba() throws Exception {
        registrar(pago(1003L, "10.00", "4111111111111234"), null, tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.ultimos4").value("1234"));
    }

    // --- Persistencia sin datos sensibles ---------------------------------

    @Test
    void elPanElCvvYElTitularNuncaSePersistenNiSeDevuelven() throws Exception {
        registrar(pago(1004L, "99.99", TARJETA_APROBADA), null, tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(content().string(not(containsString(TARJETA_APROBADA))))
                .andExpect(content().string(not(containsString("MARIA FERNANDEZ"))))
                .andExpect(content().string(not(containsString("\"123\""))));

        Integer conDatosSensibles = jdbc.queryForObject(
                "select count(*) from pagos where numero_tarjeta is not null or titular is not null", Integer.class);
        assertThat(conDatosSensibles).isZero();

        Pago guardado = pagos.findAll().getFirst();
        assertThat(guardado.getUltimos4()).isEqualTo("0000");
        assertThat(guardado.getMonto()).isEqualByComparingTo("99.99");
        assertThat(guardado.getOperacion()).isEqualTo("PAGO-" + guardado.getId());
        assertThat(guardado.getIdCliente()).isEqualTo(42L);
    }

    // --- Idempotencia -----------------------------------------------------

    @Test
    void repetirLaCabeceraIdempotencyKeyDevuelveElMismoPago() throws Exception {
        String cuerpo = pago(1005L, "500.00", TARJETA_APROBADA);

        String primero = registrar(cuerpo, "cobro-1005", tokenCliente(42L))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        registrar(cuerpo, "cobro-1005", tokenCliente(42L))
                .andExpect(status().isOk())
                .andExpect(content().json(primero, true));

        assertThat(pagos.count()).isEqualTo(1);
    }

    @Test
    void sinCabeceraElPedidoEsLaClaveDeIdempotencia() throws Exception {
        String cuerpo = pago(1006L, "75.00", TARJETA_APROBADA);

        registrar(cuerpo, null, tokenCliente(42L)).andExpect(status().isCreated());
        registrar(cuerpo, null, tokenCliente(42L)).andExpect(status().isOk());

        assertThat(pagos.count()).isEqualTo(1);
    }

    @Test
    void laMismaClaveConOtroMontoEsUnConflicto() throws Exception {
        registrar(pago(1007L, "100.00", TARJETA_APROBADA), "cobro-1007", tokenCliente(42L))
                .andExpect(status().isCreated());

        registrar(pago(1007L, "999.00", TARJETA_APROBADA), "cobro-1007", tokenCliente(42L))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(pagos.count()).isEqualTo(1);
    }

    @Test
    void unPedidoNoAcumulaDosPagosAprobados() throws Exception {
        registrar(pago(1008L, "300.00", TARJETA_APROBADA), "intento-a", tokenCliente(42L))
                .andExpect(status().isCreated());

        registrar(pago(1008L, "300.00", TARJETA_APROBADA), "intento-b", tokenCliente(42L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"));

        assertThat(pagos.count()).isEqualTo(1);
    }

    @Test
    void unPagoRechazadoPermiteUnNuevoIntentoConOtraClave() throws Exception {
        registrar(pago(1009L, "120.00", TARJETA_RECHAZADA), "intento-1", tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"));

        registrar(pago(1009L, "120.00", TARJETA_APROBADA), "intento-2", tokenCliente(42L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("APROBADO"));

        assertThat(pagos.count()).isEqualTo(2);
    }

    // --- Consulta y propiedad ---------------------------------------------

    @Test
    void elDuenoConsultaSuPago() throws Exception {
        Long id = idDelPrimero(1010L);

        mockMvc.perform(get("/api/pagos/{id}", id).header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.idPedido").value(1010));
    }

    @Test
    void unClienteNoPuedeVerElPagoDeOtro() throws Exception {
        Long id = idDelPrimero(1011L);

        mockMvc.perform(get("/api/pagos/{id}", id).header(HttpHeaders.AUTHORIZATION, tokenCliente(99L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unAdminVeCualquierPago() throws Exception {
        Long id = idDelPrimero(1012L);

        mockMvc.perform(get("/api/pagos/{id}", id).header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void unClienteSinClaimIdClienteNoPuedePagar() throws Exception {
        registrar(pago(1013L, "50.00", TARJETA_APROBADA), null, token("CLIENTE", null))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        assertThat(pagos.count()).isZero();
    }

    @Test
    void unEmpleadoNoPuedePagar() throws Exception {
        registrar(pago(1014L, "50.00", TARJETA_APROBADA), null, token("EMPLEADO", null))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenElPagoDevuelve401() throws Exception {
        registrar(pago(1015L, "50.00", TARJETA_APROBADA), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void unPagoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/pagos/{id}", 999_999L).header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void consultarPorPedidoListaLosIntentos() throws Exception {
        registrar(pago(1016L, "80.00", TARJETA_RECHAZADA), "intento-1", tokenCliente(42L));
        registrar(pago(1016L, "80.00", TARJETA_APROBADA), "intento-2", tokenCliente(42L));

        mockMvc.perform(get("/api/pagos/pedido/{idPedido}", 1016L)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].estado").value("RECHAZADO"))
                .andExpect(jsonPath("$[1].estado").value("APROBADO"));
    }

    // --- Ruta interna -----------------------------------------------------

    @Test
    void elEndpointInternoExigeServiceKey() throws Exception {
        Long id = idDelPrimero(1017L);

        mockMvc.perform(get("/internal/pagos/{id}", id))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/internal/pagos/{id}", id)
                        .header("X-Service-Key", "clave-equivocada"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/pagos/{id}", id).header("X-Service-Key", serviceKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void elEndpointInternoListaLosPagosDelPedido() throws Exception {
        registrar(pago(1018L, "40.00", TARJETA_APROBADA), null, tokenCliente(42L));

        mockMvc.perform(get("/internal/pagos/pedido/{idPedido}", 1018L)
                        .header("X-Service-Key", serviceKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void elPostInternoExigeServiceKey() throws Exception {
        String cuerpo = """
                {"idPedido":1030,"idCliente":42,"monto":90.00,"metodo":"TARJETA",
                 "numeroTarjeta":"%s","titular":"MARIA FERNANDEZ","vencimiento":"12/29","cvv":"123"}
                """.formatted(TARJETA_APROBADA);

        mockMvc.perform(post("/internal/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/internal/pagos")
                        .header("X-Service-Key", "clave-invalida")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void elPostInternoRegistraPagoConIdClienteYPreservaPropiedadYSinPan() throws Exception {
        String cuerpo = """
                {"idPedido":1031,"idCliente":42,"monto":150.00,"metodo":"TARJETA",
                 "numeroTarjeta":"%s","titular":"MARIA FERNANDEZ","vencimiento":"12/29","cvv":"123"}
                """.formatted(TARJETA_APROBADA);

        String respuesta = mockMvc.perform(post("/internal/pagos")
                        .header("X-Service-Key", serviceKey)
                        .header("Idempotency-Key", "PEDIDO-1031")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPedido").value(1031))
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.ultimos4").value("0000"))
                .andReturn().getResponse().getContentAsString();

        assertThat(respuesta).doesNotContain(TARJETA_APROBADA).doesNotContain("123").doesNotContain("MARIA FERNANDEZ");
        Long idPago = Long.valueOf(respuesta.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(get("/api/pagos/{id}", idPago)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idPago));

        mockMvc.perform(get("/api/pagos/{id}", idPago)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(99L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elPostInternoRespetaIdempotenciaYSimuladorRechazado() throws Exception {
        String rechazado = """
                {"idPedido":1032,"idCliente":42,"monto":60.00,"metodo":"TARJETA",
                 "numeroTarjeta":"%s","titular":"MARIA FERNANDEZ","vencimiento":"12/29","cvv":"123"}
                """.formatted(TARJETA_RECHAZADA);

        mockMvc.perform(post("/internal/pagos")
                        .header("X-Service-Key", serviceKey)
                        .header("Idempotency-Key", "saga-1032-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rechazado))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.ultimos4").value("0001"));

        mockMvc.perform(post("/internal/pagos")
                        .header("X-Service-Key", serviceKey)
                        .header("Idempotency-Key", "saga-1032-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rechazado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"));

        String otroMonto = """
                {"idPedido":1032,"idCliente":42,"monto":75.00,"metodo":"TARJETA",
                 "numeroTarjeta":"%s","titular":"MARIA FERNANDEZ","vencimiento":"12/29","cvv":"123"}
                """.formatted(TARJETA_RECHAZADA);

        mockMvc.perform(post("/internal/pagos")
                        .header("X-Service-Key", serviceKey)
                        .header("Idempotency-Key", "saga-1032-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(otroMonto))
                .andExpect(status().isConflict());
    }

    // --- Validacion -------------------------------------------------------

    @Test
    void unCvvInvalidoDevuelve400() throws Exception {
        String cuerpo = """
                {"idPedido":1019,"monto":10.00,"metodo":"TARJETA",
                 "numeroTarjeta":"4111111111110000","titular":"MARIA","vencimiento":"12/29","cvv":"12"}
                """;
        registrar(cuerpo, null, tokenCliente(42L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void unVencimientoInvalidoDevuelve400() throws Exception {
        String cuerpo = """
                {"idPedido":1020,"monto":10.00,"metodo":"TARJETA",
                 "numeroTarjeta":"4111111111110000","titular":"MARIA","vencimiento":"13/29","cvv":"123"}
                """;
        registrar(cuerpo, null, tokenCliente(42L)).andExpect(status().isBadRequest());
    }

    @Test
    void unMontoNoPositivoDevuelve400() throws Exception {
        registrar(pago(1021L, "0.00", TARJETA_APROBADA), null, tokenCliente(42L))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unaTarjetaConLetrasDevuelve400() throws Exception {
        registrar(pago(1022L, "10.00", "4111-1111-1111-0000"), null, tokenCliente(42L))
                .andExpect(status().isBadRequest());
    }

    // --- Utilidades -------------------------------------------------------

    private Long idDelPrimero(Long idPedido) throws Exception {
        String respuesta = registrar(pago(idPedido, "25.00", TARJETA_APROBADA), null, tokenCliente(42L))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(respuesta.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private ResultActions registrar(String cuerpo, String idempotencyKey, String autorizacion) throws Exception {
        var peticion = post("/api/pagos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo);
        if (idempotencyKey != null) {
            peticion.header("Idempotency-Key", idempotencyKey);
        }
        if (autorizacion != null) {
            peticion.header(HttpHeaders.AUTHORIZATION, autorizacion);
        }
        return mockMvc.perform(peticion);
    }

    private static String pago(Long idPedido, String monto, String numeroTarjeta) {
        return """
                {"idPedido":%d,"monto":%s,"metodo":"TARJETA",
                 "numeroTarjeta":"%s","titular":"MARIA FERNANDEZ","vencimiento":"12/29","cvv":"123"}
                """.formatted(idPedido, monto, numeroTarjeta);
    }

    private String tokenCliente(Long idCliente) {
        return token("CLIENTE", idCliente);
    }

    private String token(String rol, Long idCliente) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 30, idCliente);
    }
}
