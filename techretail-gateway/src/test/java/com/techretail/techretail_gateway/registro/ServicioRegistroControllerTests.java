package com.techretail.techretail_gateway.registro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techretail.techretail_gateway.security.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Pruebas integrales del catalogo UDDI en {@code techretail-gateway} sobre
 * {@code JdbcTemplate} + Flyway V2 + H2 (D10, P6).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServicioRegistroControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private Environment environment;

    @Value("${techretail.internal.service-key}")
    private String serviceKey;

    @AfterEach
    void limpiarExtras() {
        jdbcTemplate.update(
                "DELETE FROM servicios_registro WHERE nombre IN ('techretail-analitica', 'techretail-buscador')");
    }

    @Test
    void elSeedV2CargaLosDiezServiciosYGetEsPublicoConCorp() throws Exception {
        mockMvc.perform(get("/api/registro/servicios"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].nombre").value("techretail-cliente"))
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"))
                .andExpect(jsonPath("$[6].nombre").value("techretail-facturacion-sunat"))
                .andExpect(jsonPath("$[6].protocolo").value("SOAP"))
                .andExpect(jsonPath("$[6].formato").value("XML"))
                .andExpect(jsonPath("$[6].wsdl").value("http://localhost:8087/ws/facturacion?wsdl"));
    }

    @Test
    void getPorNombreEsPublicoYDevuelve404ConCorpSiNoExiste() throws Exception {
        mockMvc.perform(get("/api/registro/servicios/techretail-pedido"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.nombre").value("techretail-pedido"))
                .andExpect(jsonPath("$.url").value("http://localhost:8083"));

        mockMvc.perform(get("/api/registro/servicios/servicio-inexistente"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void postPublishRechazaAnonimoClaveInvalidaClienteYEmpleado() throws Exception {
        String valido = """
                {
                  "nombre": "techretail-analitica",
                  "url": "http://localhost:8095",
                  "descripcion": "Analitica de ventas",
                  "version": "1.0"
                }
                """;

        mockMvc.perform(post("/api/registro/servicios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valido))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/registro/servicios")
                        .header("X-Service-Key", "clave-incorrecta")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valido))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/registro/servicios")
                        .header(HttpHeaders.AUTHORIZATION, bearer("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valido))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/registro/servicios")
                        .header(HttpHeaders.AUTHORIZATION, bearer("EMPLEADO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valido))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminYServiceKeyPublicanDuplicadoDa409UrlInvalidaDa400YPutActualiza() throws Exception {
        String analitica = """
                {
                  "nombre": "techretail-analitica",
                  "url": "http://localhost:8095",
                  "descripcion": "Analitica de ventas",
                  "version": "1.2"
                }
                """;

        mockMvc.perform(post("/api/registro/servicios")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analitica))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.nombre").value("techretail-analitica"))
                .andExpect(jsonPath("$.protocolo").value("REST"))
                .andExpect(jsonPath("$.formato").value("JSON"))
                .andExpect(jsonPath("$.version").value("1.2"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"));

        // Duplicado -> 409
        mockMvc.perform(post("/api/registro/servicios")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(analitica))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // X-Service-Key tambien puede publicar y actualizar estado
        String buscador = """
                {
                  "nombre": "techretail-buscador",
                  "url": "https://buscador.techretail.internal:8443",
                  "descripcion": "Indice de busqueda",
                  "version": "2.0"
                }
                """;

        mockMvc.perform(post("/api/registro/servicios")
                        .header("X-Service-Key", serviceKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(buscador))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("techretail-buscador"));

        String baja = """
                {
                  "nombre": "techretail-buscador",
                  "url": "https://buscador.techretail.internal:8443",
                  "descripcion": "Indice en mantenimiento",
                  "version": "2.0",
                  "estado": "INACTIVO"
                }
                """;

        mockMvc.perform(put("/api/registro/servicios/techretail-buscador")
                        .header("X-Service-Key", serviceKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(baja))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO"));

        // URL invalida -> 400
        String urlMala = """
                {
                  "nombre": "techretail-malo",
                  "url": "ftp://servidor-interno/recurso",
                  "descripcion": "Esquema no soportado"
                }
                """;

        mockMvc.perform(post("/api/registro/servicios")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(urlMala))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void ningunaRutaProxyInterceptaApiRegistroNiApiFacturacion() {
        PathPatternParser parser = new PathPatternParser();
        List<PathPattern> patrones = new ArrayList<>();
        for (int i = 0; ; i++) {
            String valor = environment.getProperty(
                    "spring.cloud.gateway.server.webmvc.routes[" + i + "].predicates[0]");
            if (valor == null) {
                break;
            }
            if (valor.startsWith("Path=")) {
                patrones.add(parser.parse(valor.substring("Path=".length())));
            }
        }

        assertThat(patrones).noneSatisfy(p ->
                assertThat(p.matches(PathContainer.parsePath("/api/registro/servicios"))).isTrue());
        assertThat(patrones).noneSatisfy(p ->
                assertThat(p.matches(PathContainer.parsePath("/api/registro/servicios/techretail-pedido"))).isTrue());
        assertThat(patrones).noneSatisfy(p ->
                assertThat(p.matches(PathContainer.parsePath("/api/facturacion/boletas"))).isTrue());
    }

    private String bearer(String rol) {
        SecretKey clave = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        Instant ahora = Instant.now();
        return "Bearer " + Jwts.builder()
                .setSubject("admin@techretail.pe")
                .claim("rol", rol)
                .claim("idUsuario", 1L)
                .setIssuer(jwtProperties.getIssuer())
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(5, ChronoUnit.MINUTES)))
                .signWith(clave, SignatureAlgorithm.HS256)
                .compact();
    }
}
