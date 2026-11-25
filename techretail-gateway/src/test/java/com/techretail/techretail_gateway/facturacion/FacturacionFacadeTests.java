package com.techretail.techretail_gateway.facturacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sun.net.httpserver.HttpServer;
import com.techretail.techretail_gateway.error.GatewayNegocioException;
import com.techretail.techretail_gateway.security.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

/**
 * Pruebas de contrato y seguridad de la fachada {@code POST /api/facturacion/boletas}
 * (JSON -> SOAP 1.1 -> XML -> JSON) sin Docker (D2, D9, P6).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FacturacionFacadeTests {

    private static HttpServer soapStubServer;
    private static final AtomicReference<RespuestaStub> RESPUESTA_STUB = new AtomicReference<>();
    private static final AtomicReference<String> ULTIMA_SERVICE_KEY = new AtomicReference<>();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProperties jwtProperties;

    @BeforeAll
    static void iniciarStubSoap() throws Exception {
        soapStubServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        soapStubServer.createContext("/ws/facturacion", exchange -> {
            ULTIMA_SERVICE_KEY.set(exchange.getRequestHeaders().getFirst("X-Service-Key"));
            exchange.getRequestBody().readAllBytes();
            RespuestaStub actual = RESPUESTA_STUB.get();
            byte[] bytes = actual.cuerpo().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=utf-8");
            exchange.sendResponseHeaders(actual.codigo(), bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        soapStubServer.start();
    }

    @AfterAll
    static void detenerStubSoap() {
        if (soapStubServer != null) {
            soapStubServer.stop(0);
        }
    }

    @DynamicPropertySource
    static void propiedadesStub(DynamicPropertyRegistry registry) {
        registry.add(
                "techretail.servicios.facturacion-url",
                () -> "http://127.0.0.1:" + soapStubServer.getAddress().getPort());
    }

    // --- 1. Pruebas unitarias con MockRestServiceServer -------------------

    @Test
    void clienteFacadeConstruyeSobreSoapValidaXxeYTraduceFaults() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://facturacion.mock:8087");
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        FacturacionSoapFacadeClient client = new FacturacionSoapFacadeClient(builder.build(), "key-test");

        String xmlEmitida = xmlFacturaResponse("F001-00000010", "EMITIDA", "2026-11-24");
        mockServer.expect(requestTo("http://facturacion.mock:8087/ws/facturacion"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(MockRestRequestMatchers.header("X-Service-Key", "key-test"))
                .andExpect(content().string(Matchers.containsString("<fac:ruc>20123456780</fac:ruc>")))
                .andExpect(content().string(Matchers.containsString("<fac:monto>250.00</fac:monto>")))
                .andExpect(content().string(Matchers.containsString("<fac:idPedido>55</fac:idPedido>")))
                .andRespond(withSuccess(xmlEmitida, MediaType.TEXT_XML));

        BoletaFacturacionResponse ok = client.emitirBoleta(
                new BoletaFacturacionRequest("20123456780", new BigDecimal("250.00"), "Boleta mostrador", 55L));
        assertThat(ok.numeroFactura()).isEqualTo("F001-00000010");
        assertThat(ok.estado()).isEqualTo("EMITIDA");
        mockServer.verify();

        // Downstream 503 -> 502 Bad Gateway
        mockServer.reset();
        mockServer.expect(requestTo("http://facturacion.mock:8087/ws/facturacion"))
                .andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> client.emitirBoleta(
                        new BoletaFacturacionRequest("20123456780", new BigDecimal("10.00"), "Prueba", null)))
                .isInstanceOf(GatewayNegocioException.class)
                .satisfies(ex -> assertThat(((GatewayNegocioException) ex).getStatus())
                        .isEqualTo(HttpStatus.BAD_GATEWAY));

        // SOAP Fault de cliente -> 400 Bad Request con detalle
        mockServer.reset();
        String clientFault = """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body>
                    <SOAP-ENV:Fault>
                      <faultcode>SOAP-ENV:Client</faultcode>
                      <faultstring>Solicitud de factura invalida</faultstring>
                      <detail>
                        <fac:detalle xmlns:fac="http://techretail.com/facturacion">ruc invalido</fac:detalle>
                      </detail>
                    </SOAP-ENV:Fault>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """;
        mockServer.expect(requestTo("http://facturacion.mock:8087/ws/facturacion"))
                .andRespond(withServerError().body(clientFault).contentType(MediaType.TEXT_XML));

        assertThatThrownBy(() -> client.emitirBoleta(
                        new BoletaFacturacionRequest("20123456780", new BigDecimal("10.00"), "Prueba", null)))
                .isInstanceOf(GatewayNegocioException.class)
                .satisfies(ex -> {
                    GatewayNegocioException neg = (GatewayNegocioException) ex;
                    assertThat(neg.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(neg.getMessage()).contains("ruc invalido");
                });

        // XXE bloqueado -> 502
        String xxe = """
                <?xml version="1.0"?>
                <!DOCTYPE lolz [ <!ENTITY xxe "bloqueado"> ]>
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"/>
                """;
        assertThatThrownBy(() -> FacturacionSoapFacadeClient.parsearRespuesta(xxe))
                .isInstanceOf(GatewayNegocioException.class)
                .satisfies(ex -> assertThat(((GatewayNegocioException) ex).getStatus())
                        .isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    // --- 2. Integracion completa en el Gateway contra stub HTTP -----------

    @Test
    void fachadaExigeAdminOEmpleadoYEmiteCorp() throws Exception {
        String cuerpo = """
                { "ruc": "20123456780", "monto": 120.00, "descripcion": "Venta mostrador" }
                """;

        mockMvc.perform(post("/api/facturacion/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));

        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
    }

    @Test
    void caminoFelizYRechazadaPorEmpleadoYAdminTransformanSoapAJson() throws Exception {
        RESPUESTA_STUB.set(new RespuestaStub(
                200, xmlFacturaResponse("F001-00000101", "EMITIDA", "2026-11-24")));

        String cuerpoEmitida = """
                { "ruc": "20123456780", "monto": 350.50, "descripcion": "Monitor 27 pulgadas", "idPedido": 1001 }
                """;

        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("EMPLEADO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoEmitida))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"))
                .andExpect(jsonPath("$.numeroFactura").value("F001-00000101"))
                .andExpect(jsonPath("$.estado").value("EMITIDA"))
                .andExpect(jsonPath("$.fechaEmision").value("2026-11-24"))
                .andExpect(jsonPath("$.ruc").value("20123456780"))
                .andExpect(jsonPath("$.monto").value(350.50))
                .andExpect(jsonPath("$.idPedido").value(1001));

        assertThat(ULTIMA_SERVICE_KEY.get()).isNotBlank();

        // RECHAZADA por SUNAT sigue devolviendo JSON estructurado con estado RECHAZADA
        RESPUESTA_STUB.set(new RespuestaStub(
                200, xmlFacturaResponse("F001-00000102", "RECHAZADA", "2026-11-24")));

        String cuerpoRechazada = """
                { "ruc": "20123456781", "monto": 99.90, "descripcion": "Teclado USB" }
                """;

        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpoRechazada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroFactura").value("F001-00000102"))
                .andExpect(jsonPath("$.estado").value("RECHAZADA"));
    }

    @Test
    void validacion400SoapFault400YErrorDownstream502SeMapeanLimpiamente() throws Exception {
        // Validacion Bean Validation (RUC de 3 digitos) -> 400 sin tocar downstream
        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruc\":\"123\",\"monto\":50.00,\"descripcion\":\"Invalida\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // SOAP Fault de cliente desde downstream -> 400
        String soapClientFault = """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body>
                    <SOAP-ENV:Fault>
                      <faultcode>SOAP-ENV:Client</faultcode>
                      <faultstring>Solicitud de factura invalida</faultstring>
                    </SOAP-ENV:Fault>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """;
        RESPUESTA_STUB.set(new RespuestaStub(500, soapClientFault));

        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruc\":\"20123456780\",\"monto\":50.00,\"descripcion\":\"Prueba Fault\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Error 503 downstream -> 502 Bad Gateway
        RESPUESTA_STUB.set(new RespuestaStub(503, "Service Unavailable"));

        mockMvc.perform(post("/api/facturacion/boletas")
                        .header(HttpHeaders.AUTHORIZATION, bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruc\":\"20123456780\",\"monto\":50.00,\"descripcion\":\"Prueba 503\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }

    @Test
    void wsdlDirectoEnWsFacturacionSigueProtegidoParaAdminYEmpleado() throws Exception {
        mockMvc.perform(get("/ws/facturacion.wsdl"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/ws/facturacion.wsdl")
                        .header(HttpHeaders.AUTHORIZATION, bearer("CLIENTE")))
                .andExpect(status().isForbidden());
    }

    private static String xmlFacturaResponse(String numero, String estado, String fecha) {
        return """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body>
                    <ns2:FacturaResponse xmlns:ns2="http://techretail.com/facturacion">
                      <ns2:numeroFactura>%s</ns2:numeroFactura>
                      <ns2:estado>%s</ns2:estado>
                      <ns2:fechaEmision>%s</ns2:fechaEmision>
                    </ns2:FacturaResponse>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """.formatted(numero, estado, fecha);
    }

    private String bearer(String rol) {
        SecretKey clave = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        Instant ahora = Instant.now();
        return "Bearer " + Jwts.builder()
                .setSubject("operador@techretail.pe")
                .claim("rol", rol)
                .claim("idUsuario", 2L)
                .setIssuer(jwtProperties.getIssuer())
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(5, ChronoUnit.MINUTES)))
                .signWith(clave, SignatureAlgorithm.HS256)
                .compact();
    }

    private record RespuestaStub(int codigo, String cuerpo) {
    }
}
