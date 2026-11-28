package com.techretail.techretail_autenticacion.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.techretail.techretail_autenticacion.TokensDePrueba;
import com.techretail.techretail_autenticacion.security.JwtProperties;
import com.techretail.techretail_autenticacion.security.JwtService;
import com.techretail.techretail_autenticacion.security.Rol;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
 * Contrato de la gestion minima de usuarios y roles (D13).
 *
 * <p>{@code GET /api/usuarios} y {@code PUT /api/usuarios/{id}/rol} exigen
 * ADMIN en la cadena de seguridad y en {@code @PreAuthorize}: un EMPLEADO o
 * CLIENTE autenticado recibe {@code 403}. El rol se valida contra el catalogo
 * y nunca se expone el hash de la contrasena.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsuarioControllerTests {

    private static final String PASSWORD = "Clave123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void adminListaLosUsuariosSinExponerElHashDePassword() throws Exception {
        long idAdmin = crearUsuario("admin.listado@techretail.pe", Rol.ADMIN, null);
        crearUsuario("cliente.listado@techretail.pe", Rol.CLIENTE, 77L);

        MvcResult respuesta = mockMvc.perform(get("/api/usuarios")
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.listado@techretail.pe", Rol.ADMIN, null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = leer(respuesta);
        assertThat(cuerpo.isArray()).isTrue();
        assertThat(cuerpo.size()).isGreaterThanOrEqualTo(2);
        assertThat(buscarPorUsuario(cuerpo, "admin.listado@techretail.pe").get("rol").asText()).isEqualTo("ADMIN");
        assertThat(respuesta.getResponse().getContentAsString())
                .as("el listado jamas incluye el hash de la contrasena")
                .doesNotContain("password")
                .doesNotContain("$2");

        JsonNode cliente = buscarPorUsuario(cuerpo, "cliente.listado@techretail.pe");
        assertThat(cliente.get("rol").asText()).isEqualTo("CLIENTE");
        assertThat(cliente.get("estado").asText()).isEqualTo("ACTIVO");
        assertThat(cliente.get("idCliente").asLong()).isEqualTo(77L);
        assertThat(cliente.get("idUsuario").asLong()).isPositive();
    }

    @Test
    void adminCambiaElRolYQuedaPersistido() throws Exception {
        long idAdmin = crearUsuario("admin.cambio@techretail.pe", Rol.ADMIN, null);
        long idObjetivo = crearUsuario("objetivo.cambio@techretail.pe", Rol.CLIENTE, null);

        MvcResult respuesta = mockMvc.perform(put("/api/usuarios/{id}/rol", idObjetivo)
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.cambio@techretail.pe", Rol.ADMIN, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"EMPLEADO\"}"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = leer(respuesta);
        assertThat(cuerpo.get("idUsuario").asLong()).isEqualTo(idObjetivo);
        assertThat(cuerpo.get("rol").asText()).isEqualTo("EMPLEADO");
        assertThat(rolEnBaseDeDatos(idObjetivo)).isEqualTo("EMPLEADO");
    }

    @Test
    void elRolSeNormalizaConPrefijoRoleYMayusculas() throws Exception {
        long idAdmin = crearUsuario("admin.normaliza@techretail.pe", Rol.ADMIN, null);

        MvcResult respuesta = mockMvc.perform(get("/api/usuarios")
                .header(HttpHeaders.AUTHORIZATION,
                        TokensDePrueba.bearer("role_admin", jwtProperties.getSecret(), jwtProperties.getIssuer(),
                                idAdmin, null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void unRolFueraDelCatalogoDevuelve400() throws Exception {
        long idAdmin = crearUsuario("admin.rol.invalido@techretail.pe", Rol.ADMIN, null);
        long idObjetivo = crearUsuario("objetivo.rol.invalido@techretail.pe", Rol.CLIENTE, null);

        MvcResult respuesta = mockMvc.perform(put("/api/usuarios/{id}/rol", idObjetivo)
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.rol.invalido@techretail.pe", Rol.ADMIN, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"SUPERADMIN\"}"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
        assertThat(leer(respuesta).get("message").asText()).contains("rol fuera del catalogo");
        assertThat(rolEnBaseDeDatos(idObjetivo)).as("un rol invalido no cambia nada").isEqualTo("CLIENTE");
    }

    @Test
    void unRolEnBlancoDevuelve400() throws Exception {
        long idAdmin = crearUsuario("admin.rol.blanco@techretail.pe", Rol.ADMIN, null);
        long idObjetivo = crearUsuario("objetivo.rol.blanco@techretail.pe", Rol.CLIENTE, null);

        MvcResult respuesta = mockMvc.perform(put("/api/usuarios/{id}/rol", idObjetivo)
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.rol.blanco@techretail.pe", Rol.ADMIN, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"\"}"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void unUsuarioInexistenteDevuelve404() throws Exception {
        long idAdmin = crearUsuario("admin.404@techretail.pe", Rol.ADMIN, null);

        MvcResult respuesta = mockMvc.perform(put("/api/usuarios/{id}/rol", 999_999L)
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.404@techretail.pe", Rol.ADMIN, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"EMPLEADO\"}"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(404);
        assertThat(leer(respuesta).get("message").asText()).isEqualTo("Usuario no encontrado");
    }

    @Test
    void sinTokenDevuelve401EnAmbosEndpoints() throws Exception {
        long idObjetivo = crearUsuario("objetivo.401@techretail.pe", Rol.CLIENTE, null);

        MvcResult listado = mockMvc.perform(get("/api/usuarios")).andReturn();
        MvcResult cambio = mockMvc.perform(put("/api/usuarios/{id}/rol", idObjetivo)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":\"EMPLEADO\"}"))
                .andReturn();

        assertThat(listado.getResponse().getStatus()).isEqualTo(401);
        assertThat(cambio.getResponse().getStatus()).isEqualTo(401);
        assertThat(leer(listado).get("status").asInt()).isEqualTo(401);
    }

    @Test
    void empleadoYClienteNoPuedenGestionarUsuarios() throws Exception {
        long idEmpleado = crearUsuario("empleado.403@techretail.pe", Rol.EMPLEADO, null);
        long idCliente = crearUsuario("cliente.403@techretail.pe", Rol.CLIENTE, 5L);
        long idObjetivo = crearUsuario("objetivo.403@techretail.pe", Rol.CLIENTE, null);

        for (Rol rol : new Rol[] {Rol.EMPLEADO, Rol.CLIENTE}) {
            String autorizacion = rol == Rol.EMPLEADO
                    ? token(idEmpleado, "empleado.403@techretail.pe", Rol.EMPLEADO, null)
                    : token(idCliente, "cliente.403@techretail.pe", Rol.CLIENTE, 5L);

            MvcResult listado = mockMvc.perform(get("/api/usuarios")
                    .header(HttpHeaders.AUTHORIZATION, autorizacion))
                    .andReturn();
            MvcResult cambio = mockMvc.perform(put("/api/usuarios/{id}/rol", idObjetivo)
                    .header(HttpHeaders.AUTHORIZATION, autorizacion)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"rol\":\"ADMIN\"}"))
                    .andReturn();

            assertThat(listado.getResponse().getStatus()).as("listado con rol %s", rol).isEqualTo(403);
            assertThat(cambio.getResponse().getStatus()).as("cambio de rol con rol %s", rol).isEqualTo(403);
        }

        assertThat(rolEnBaseDeDatos(idObjetivo)).as("un 403 no cambia el rol").isEqualTo("CLIENTE");
    }

    @Test
    void unTokenFirmadoConOtroSecretoDevuelve401() throws Exception {
        MvcResult respuesta = mockMvc.perform(get("/api/usuarios")
                .header(HttpHeaders.AUTHORIZATION, TokensDePrueba.bearer("ADMIN",
                        TokensDePrueba.SECRETO_AJENO, jwtProperties.getIssuer(), 1L, null)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(401);
        assertThat(leer(respuesta).get("message").asText()).isEqualTo("token invalido o expirado");
    }

    @Test
    void unTokenExpiradoDevuelve401() throws Exception {
        MvcResult respuesta = mockMvc.perform(get("/api/usuarios")
                .header(HttpHeaders.AUTHORIZATION, TokensDePrueba.bearerExpirado("ADMIN",
                        jwtProperties.getSecret(), jwtProperties.getIssuer(), 1L)))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void unCuerpoIlegibleDevuelve400YNoUnStackTrace() throws Exception {
        long idAdmin = crearUsuario("admin.cuerpo@techretail.pe", Rol.ADMIN, null);

        MvcResult respuesta = mockMvc.perform(put("/api/usuarios/{id}/rol", 1L)
                .header(HttpHeaders.AUTHORIZATION, token(idAdmin, "admin.cuerpo@techretail.pe", Rol.ADMIN, null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rol\":"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
        assertThat(leer(respuesta).get("message").asText()).doesNotContain("Exception");
    }

    private long crearUsuario(String usuario, Rol rol, Long idCliente) throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"usuario":"%s","password":"%s","nombre":"Usuario de prueba"}
                        """.formatted(usuario, PASSWORD)))
                .andReturn();

        jdbcTemplate.update("""
                UPDATE usuarios SET id_rol = (SELECT id FROM roles WHERE nombre = ?), id_cliente = ?
                WHERE usuario = ?
                """, rol.name(), idCliente, usuario);

        return jdbcTemplate.queryForObject("SELECT id FROM usuarios WHERE usuario = ?", Long.class, usuario);
    }

    private String token(long idUsuario, String usuario, Rol rol, Long idCliente) {
        return "Bearer " + jwtService.emitir(usuario, rol, idUsuario, idCliente);
    }

    private String rolEnBaseDeDatos(long idUsuario) {
        return jdbcTemplate.queryForObject("""
                SELECT r.nombre FROM usuarios u JOIN roles r ON r.id = u.id_rol WHERE u.id = ?
                """, String.class, idUsuario);
    }

    private JsonNode buscarPorUsuario(JsonNode listado, String usuario) {
        for (JsonNode nodo : listado) {
            if (usuario.equals(nodo.get("usuario").asText())) {
                return nodo;
            }
        }
        throw new AssertionError("No se encontro el usuario " + usuario + " en el listado");
    }

    private JsonNode leer(MvcResult resultado) throws Exception {
        return objectMapper.readTree(resultado.getResponse().getContentAsString());
    }
}
