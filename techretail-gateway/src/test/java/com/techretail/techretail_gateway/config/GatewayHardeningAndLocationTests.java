package com.techretail.techretail_gateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import com.techretail.techretail_gateway.security.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.server.mvc.config.GatewayMvcProperties;
import org.springframework.cloud.gateway.server.mvc.config.RouteProperties;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Pruebas unitarias y de integracion real del filtro de reescritura de
 * {@code Location}, simetria de {@code PUT /api/pedidos/{id}/estado}, CORP y no
 * exposicion de Swagger por el Gateway (P6).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class GatewayHardeningAndLocationTests {

    private static HttpServer productoStubServer;
    private static int puertoProductoInterno;

    @Value("${local.server.port}")
    private int puertoGateway;

    @Autowired
    private JwtProperties jwtProperties;

    @BeforeAll
    static void iniciarProductoStub() {
        asegurarProductoStub();
    }

    private static synchronized int asegurarProductoStub() {
        if (productoStubServer == null) {
            try {
                productoStubServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                puertoProductoInterno = productoStubServer.getAddress().getPort();
                productoStubServer.createContext("/api/productos", exchange -> {
                    exchange.getRequestBody().readAllBytes();
                    byte[] body = "{\"id\":777,\"nombre\":\"SSD NVMe\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    // Simula microservicio devolviendo su propio host/puerto interno en Location
                    exchange.getResponseHeaders().set(
                            "Location",
                            "http://127.0.0.1:" + puertoProductoInterno + "/api/productos/777?creado=true");
                    exchange.sendResponseHeaders(201, body.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes(body));
                    }
                });
                productoStubServer.start();
            } catch (Exception ex) {
                throw new IllegalStateException("No se pudo iniciar stub HTTP de productos", ex);
            }
        }
        return puertoProductoInterno;
    }

    @AfterAll
    static void detenerProductoStub() {
        if (productoStubServer != null) {
            productoStubServer.stop(0);
            productoStubServer = null;
        }
    }

    @DynamicPropertySource
    static void redirigirRutaProductosAlStub(DynamicPropertyRegistry registry) {
        registry.add(
                "SERVICIO_PRODUCTOS_URL",
                () -> "http://127.0.0.1:" + asegurarProductoStub());
    }

    @Test
    void filtroUnitarioReescribeOrigenInternoPreservaQueryYNoTocaExternosNiRelativos() throws Exception {
        RouteProperties ruta = new RouteProperties();
        ruta.setId("productos");
        ruta.setUri(URI.create("http://localhost:8082"));
        GatewayMvcProperties props = new GatewayMvcProperties();
        props.setRoutes(List.of(ruta));

        LocationRewriteFilter filtro = new LocationRewriteFilter(props);

        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/productos");
        req.setScheme("http");
        req.setServerName("localhost");
        req.setServerPort(8090);
        MockHttpServletResponse res = new MockHttpServletResponse();

        filtro.doFilter(req, res, (request, response) -> {
            ((jakarta.servlet.http.HttpServletResponse) response)
                    .setHeader("Location", "http://localhost:8082/api/productos/42?v=1");
        });

        assertThat(res.getHeader("Location")).isEqualTo("http://localhost:8090/api/productos/42?v=1");

        // Externos, rutas relativas y /internal/** no se alteran
        Set<LocationRewriteFilter.OrigenNormalizado> internos = Set.of(
                LocationRewriteFilter.OrigenNormalizado.desde(URI.create("http://localhost:8082")));

        assertThat(LocationRewriteFilter.reescribirLocation(
                        "/api/productos/42", "http://localhost:8090", internos))
                .isEqualTo("/api/productos/42");
        assertThat(LocationRewriteFilter.reescribirLocation(
                        "https://e-factura.sunat.gob.pe/ol-ti-itcpfegem/billService",
                        "http://localhost:8090",
                        internos))
                .isEqualTo("https://e-factura.sunat.gob.pe/ol-ti-itcpfegem/billService");
        assertThat(LocationRewriteFilter.reescribirLocation(
                        "http://localhost:8082/internal/secreto",
                        "http://localhost:8090",
                        internos))
                .isEqualTo("http://localhost:8082/internal/secreto");
    }

    @Test
    void proxyRealReescribeHeaderLocationDelMicroservicioAlPuertoDelGatewayYEmitCorp() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest peticion = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + puertoGateway + "/api/productos"))
                .header("Authorization", bearer("ADMIN"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"nombre\":\"SSD NVMe\"}"))
                .build();

        HttpResponse<String> respuesta = client.send(peticion, HttpResponse.BodyHandlers.ofString());

        assertThat(respuesta.statusCode()).isEqualTo(201);
        String location = respuesta.headers().firstValue("Location").orElse("");
        assertThat(location)
                .isEqualTo("http://localhost:" + puertoGateway + "/api/productos/777?creado=true")
                .doesNotContain(":" + puertoProductoInterno);
        assertThat(respuesta.headers().firstValue("Cross-Origin-Resource-Policy"))
                .contains("same-origin");
    }

    @Test
    void putEstadoDePedidoRechazaClienteEnElBordeYSwaggerNoSeExponePorGateway() throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // CLIENTE intentando PUT /api/pedidos/1001/estado es frenado en el propio Gateway con 403
        HttpRequest putCliente = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + puertoGateway + "/api/pedidos/1001/estado"))
                .header("Authorization", bearer("CLIENTE"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"estado\":\"FACTURADO\"}"))
                .build();

        HttpResponse<String> rPut = client.send(putCliente, HttpResponse.BodyHandlers.ofString());
        assertThat(rPut.statusCode()).isEqualTo(403);
        assertThat(rPut.headers().firstValue("Cross-Origin-Resource-Policy")).contains("same-origin");

        // Swagger / OpenAPI no queda publico en el Gateway (evita superficie en ZAP)
        HttpRequest getDocs = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + puertoGateway + "/v3/api-docs"))
                .GET()
                .build();
        HttpResponse<String> rDocs = client.send(getDocs, HttpResponse.BodyHandlers.ofString());
        assertThat(rDocs.statusCode()).isEqualTo(401);

        HttpRequest getUi = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + puertoGateway + "/swagger-ui.html"))
                .GET()
                .build();
        HttpResponse<String> rUi = client.send(getUi, HttpResponse.BodyHandlers.ofString());
        assertThat(rUi.statusCode()).isEqualTo(401);
    }

    private static byte[] bytes(byte[] data) {
        return data;
    }

    private String bearer(String rol) {
        SecretKey clave = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        Instant ahora = Instant.now();
        return "Bearer " + Jwts.builder()
                .setSubject("auditor@techretail.pe")
                .claim("rol", rol)
                .claim("idUsuario", 10L)
                .setIssuer(jwtProperties.getIssuer())
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(5, ChronoUnit.MINUTES)))
                .signWith(clave, SignatureAlgorithm.HS256)
                .compact();
    }
}
