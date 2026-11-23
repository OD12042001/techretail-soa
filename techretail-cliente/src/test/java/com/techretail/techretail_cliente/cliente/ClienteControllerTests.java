package com.techretail.techretail_cliente.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.techretail.techretail_cliente.TokensDePrueba;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Contrato de {@code /api/clientes} y {@code /internal/clientes} (S13–S15,
 * S20).
 *
 * <p>Los tokens se firman con el secreto real del perfil de pruebas; el caso
 * de propiedad usa el claim {@code idCliente} que emite autenticacion.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClienteControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    @Value("${techretail.internal.service-key}")
    private String serviceKey;

    @Test
    void adminCreaUnClienteConElContratoDeLaV1() throws Exception {
        MvcResult respuesta = crear(admin(), "Ana.Perez@TechRetail.PE", "70123456", "dni",
                "  Ana Perez  ", null);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(201);
        JsonNode cuerpo = leer(respuesta);
        assertThat(cuerpo.get("idCliente").asLong()).isPositive();
        assertThat(cuerpo.get("nombres").asText()).isEqualTo("Ana Perez");
        assertThat(cuerpo.get("tipoDocumento").asText()).isEqualTo("DNI");
        assertThat(cuerpo.get("numeroDocumento").asText()).isEqualTo("70123456");
        assertThat(cuerpo.get("email").asText()).isEqualTo("ana.perez@techretail.pe");
        assertThat(cuerpo.get("estado").asText()).isEqualTo("ACTIVO");
        assertThat(cuerpo.get("fechaRegistro").asText()).isNotBlank();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM clientes WHERE email = ?", Integer.class,
                "ana.perez@techretail.pe")).isEqualTo(1);
    }

    @Test
    void emailDuplicadoDevuelve409() throws Exception {
        crear(admin(), "duplicado.email@techretail.pe", "71000001", "DNI", "Primero", null);

        MvcResult respuesta = crear(admin(), "DUPLICADO.EMAIL@techretail.pe", "71000002", "DNI", "Segundo", null);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(respuesta).get("message").asText()).contains("email");
    }

    @Test
    void numeroDocumentoDuplicadoDevuelve409() throws Exception {
        crear(admin(), "documento.uno@techretail.pe", "72000001", "DNI", "Primero", null);

        MvcResult respuesta = crear(admin(), "documento.dos@techretail.pe", "72000001", "DNI", "Segundo", null);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(respuesta).get("message").asText()).contains("numeroDocumento");
    }

    @Test
    void unEmailInvalidoDevuelve400() throws Exception {
        MvcResult respuesta = crear(admin(), "no-es-un-email", "73000001", "DNI", "Invalido", null);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
        assertThat(leer(respuesta).get("message").asText()).contains("email");
    }

    @Test
    void unTipoDocumentoFueraDelCatalogoDevuelve400() throws Exception {
        MvcResult respuesta = crear(admin(), "tipo.invalido@techretail.pe", "74000001", "PASAPORTE",
                "Invalido", null);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
        assertThat(leer(respuesta).get("message").asText()).contains("tipoDocumento");
    }

    @Test
    void unCuerpoIlegibleDevuelve400YNoUnStackTrace() throws Exception {
        MvcResult respuesta = mockMvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombres\":"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
        assertThat(leer(respuesta).get("message").asText()).doesNotContain("Exception");
    }

    @Test
    void adminYEmpleadoListanYUnClienteRecibe403() throws Exception {
        crear(admin(), "listado@techretail.pe", "75000001", "DNI", "Listado", null);

        MvcResult comoAdmin = mockMvc.perform(get("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, admin())).andReturn();
        MvcResult comoEmpleado = mockMvc.perform(get("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null))).andReturn();
        MvcResult comoCliente = mockMvc.perform(get("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", 1L))).andReturn();

        assertThat(comoAdmin.getResponse().getStatus()).isEqualTo(200);
        assertThat(comoEmpleado.getResponse().getStatus()).isEqualTo(200);
        assertThat(comoCliente.getResponse().getStatus()).isEqualTo(403);
        assertThat(leer(comoAdmin).isArray()).isTrue();
    }

    @Test
    void unClienteLeeSuPropioRegistro() throws Exception {
        long id = idDe(crear(admin(), "propio@techretail.pe", "76000001", "DNI", "Propio", null));

        MvcResult respuesta = mockMvc.perform(get("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", id)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(respuesta).get("idCliente").asLong()).isEqualTo(id);
    }

    @Test
    void unClienteNoLeeUnRegistroAjeno() throws Exception {
        long idAjeno = idDe(crear(admin(), "ajeno@techretail.pe", "77000001", "DNI", "Ajeno", null));

        MvcResult respuesta = mockMvc.perform(get("/api/clientes/{id}", idAjeno)
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", idAjeno + 1)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(403);
        assertThat(leer(respuesta).get("message").asText()).contains("propio");
    }

    @Test
    void unClienteSinClaimIdClienteRecibe403() throws Exception {
        long id = idDe(crear(admin(), "sin.claim@techretail.pe", "78000001", "DNI", "Sin Claim", null));

        MvcResult respuesta = mockMvc.perform(get("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void sinTokenDevuelve401EnLecturaYEscritura() throws Exception {
        MvcResult lectura = mockMvc.perform(get("/api/clientes/1")).andReturn();
        MvcResult escritura = mockMvc.perform(post("/api/clientes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("sin.token@techretail.pe", "79000001", "DNI", "Sin Token", null)))
                .andReturn();

        assertThat(lectura.getResponse().getStatus()).isEqualTo(401);
        assertThat(escritura.getResponse().getStatus()).isEqualTo(401);
        assertThat(leer(lectura).get("status").asInt()).isEqualTo(401);
    }

    @Test
    void unClienteNoPuedeCrearNiActualizar() throws Exception {
        long id = idDe(crear(admin(), "sin.escritura@techretail.pe", "80000001", "DNI", "Sin Escritura", null));
        String autorizacion = token("CLIENTE", id);

        MvcResult alta = mockMvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("intruso@techretail.pe", "80000002", "DNI", "Intruso", null)))
                .andReturn();
        MvcResult cambio = mockMvc.perform(put("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("sin.escritura@techretail.pe", "80000001", "DNI", "Cambiado", null)))
                .andReturn();

        assertThat(alta.getResponse().getStatus()).isEqualTo(403);
        assertThat(cambio.getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void empleadoActualizaYLaBajaLogicaConservaLaFila() throws Exception {
        long id = idDe(crear(admin(), "baja.logica@techretail.pe", "81000001", "DNI", "Baja Logica", null));

        MvcResult actualizacion = mockMvc.perform(put("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("baja.logica@techretail.pe", "81000001", "DNI", "Baja Logica",
                        "INACTIVO")))
                .andReturn();

        assertThat(actualizacion.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(actualizacion).get("estado").asText()).isEqualTo("INACTIVO");

        MvcResult lectura = mockMvc.perform(get("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, admin())).andReturn();
        assertThat(lectura.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(lectura).get("estado").asText()).isEqualTo("INACTIVO");
        assertThat(jdbcTemplate.queryForObject("SELECT estado FROM clientes WHERE id = ?", String.class, id))
                .as("la baja logica no borra la fila")
                .isEqualTo("INACTIVO");
    }

    @Test
    void actualizarUnClienteInexistenteDevuelve404() throws Exception {
        MvcResult respuesta = mockMvc.perform(put("/api/clientes/{id}", 999_999L)
                .header(HttpHeaders.AUTHORIZATION, admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("inexistente@techretail.pe", "82000001", "DNI", "Inexistente", null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(404);
        assertThat(leer(respuesta).get("message").asText()).isEqualTo("Cliente no encontrado");
    }

    @Test
    void actualizarConElEmailDeOtroClienteDevuelve409() throws Exception {
        crear(admin(), "ocupado@techretail.pe", "83000001", "DNI", "Ocupado", null);
        long id = idDe(crear(admin(), "libre@techretail.pe", "83000002", "DNI", "Libre", null));

        MvcResult respuesta = mockMvc.perform(put("/api/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo("ocupado@techretail.pe", "83000002", "DNI", "Libre", null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
    }

    @Test
    void laRutaInternaExigeXServiceKey() throws Exception {
        long id = idDe(crear(admin(), "interna@techretail.pe", "84000001", "DNI", "Interna", null));

        MvcResult conClave = mockMvc.perform(get("/internal/clientes/{id}", id)
                .header("X-Service-Key", serviceKey)).andReturn();
        MvcResult sinClave = mockMvc.perform(get("/internal/clientes/{id}", id)).andReturn();
        MvcResult claveInvalida = mockMvc.perform(get("/internal/clientes/{id}", id)
                .header("X-Service-Key", "clave-equivocada")).andReturn();

        assertThat(conClave.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(conClave).get("idCliente").asLong()).isEqualTo(id);
        assertThat(sinClave.getResponse().getStatus()).isEqualTo(401);
        assertThat(claveInvalida.getResponse().getStatus()).isEqualTo(401);
        assertThat(leer(sinClave).get("status").asInt()).isEqualTo(401);
    }

    @Test
    void unTokenDeClienteNoSustituyeLaClaveDeServicio() throws Exception {
        long id = idDe(crear(admin(), "interna.jwt@techretail.pe", "85000001", "DNI", "Interna JWT", null));

        MvcResult respuesta = mockMvc.perform(get("/internal/clientes/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", id)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void laRutaInternaDevuelve404ConClaveValida() throws Exception {
        MvcResult respuesta = mockMvc.perform(get("/internal/clientes/{id}", 999_999L)
                .header("X-Service-Key", serviceKey)).andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(404);
    }

    private String admin() {
        return token("ADMIN", null);
    }

    private String token(String rol, Long idCliente) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 30, idCliente);
    }

    private MvcResult crear(String autorizacion, String email, String documento, String tipo,
            String nombres, String estado) throws Exception {
        return mockMvc.perform(post("/api/clientes")
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo(email, documento, tipo, nombres, estado)))
                .andReturn();
    }

    private String cuerpo(String email, String documento, String tipo, String nombres, String estado) {
        String estadoJson = estado == null ? "" : ",\"estado\":\"%s\"".formatted(estado);
        return """
                {"nombres":"%s","tipoDocumento":"%s","numeroDocumento":"%s","email":"%s",
                 "telefono":" 999888777 ","direccion":" Av. Siempre 123 ","ciudad":" Lima "%s}
                """.formatted(nombres, tipo, documento, email, estadoJson);
    }

    private long idDe(MvcResult resultado) throws Exception {
        return leer(resultado).get("idCliente").asLong();
    }

    private JsonNode leer(MvcResult resultado) throws Exception {
        return objectMapper.readTree(resultado.getResponse().getContentAsString());
    }
}
