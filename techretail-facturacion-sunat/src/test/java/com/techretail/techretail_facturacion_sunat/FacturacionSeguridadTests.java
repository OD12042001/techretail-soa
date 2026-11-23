package com.techretail.techretail_facturacion_sunat;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * Seguridad real del endpoint SOAP y publicacion del WSDL (D3, D9).
 *
 * <p>Usa el servidor embebido: el {@code MessageDispatcherServlet} vive en
 * {@code /ws/*} y MockMvc no lo atraviesa, asi que estas pruebas hablan HTTP de
 * verdad con {@link HttpClient}.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FacturacionSeguridadTests {

    private static final String SOBRE_VALIDO = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                              xmlns:fac="http://techretail.com/facturacion">
              <soapenv:Body>
                <fac:FacturaRequest>
                  <fac:ruc>20123456780</fac:ruc>
                  <fac:monto>7000.00</fac:monto>
                  <fac:descripcion>Pedido 2001</fac:descripcion>
                  <fac:idPedido>2001</fac:idPedido>
                </fac:FacturaRequest>
              </soapenv:Body>
            </soapenv:Envelope>
            """;

    private static final String SOBRE_INVALIDO = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                              xmlns:fac="http://techretail.com/facturacion">
              <soapenv:Body>
                <fac:FacturaRequest>
                  <fac:ruc>123</fac:ruc>
                  <fac:monto>7000.00</fac:monto>
                  <fac:descripcion>Pedido 2002</fac:descripcion>
                </fac:FacturaRequest>
              </soapenv:Body>
            </soapenv:Envelope>
            """;

    @LocalServerPort
    private int puerto;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    @Value("${techretail.internal.service-key}")
    private String serviceKey;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    // --- Invocacion SOAP ---------------------------------------------------

    @Test
    void elEndpointSoapSinCredencialesDevuelve401() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, null, null);

        assertThat(respuesta.statusCode()).isEqualTo(401);
        assertThat(respuesta.body()).contains("\"status\":401");
    }

    @Test
    void unClienteNoPuedeEmitirFacturas() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, token("CLIENTE"), null);

        assertThat(respuesta.statusCode()).isEqualTo(403);
        assertThat(respuesta.body()).contains("\"status\":403");
    }

    @Test
    void unAdminEmiteLaFactura() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, token("ADMIN"), null);

        assertThat(respuesta.statusCode()).as("cuerpo=%s", respuesta.body()).isEqualTo(200);
        assertThat(respuesta.body()).contains(">EMITIDA<");
        assertThat(respuesta.body()).contains("F001-");
    }

    @Test
    void unEmpleadoEmiteLaFactura() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, token("EMPLEADO"), null);

        assertThat(respuesta.statusCode()).as("cuerpo=%s", respuesta.body()).isEqualTo(200);
        assertThat(respuesta.body()).contains(">EMITIDA<");
    }

    /** Camino que usara Pedido en P5: clave de servicio, sin JWT de persona. */
    @Test
    void laClaveDeServicioBastaParaEmitirLaFactura() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, null, serviceKey);

        assertThat(respuesta.statusCode()).as("cuerpo=%s", respuesta.body()).isEqualTo(200);
        assertThat(respuesta.body()).contains("F001-");
    }

    @Test
    void unaClaveDeServicioInvalidaDevuelve401() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_VALIDO, null, "clave-equivocada");

        assertThat(respuesta.statusCode()).isEqualTo(401);
    }

    @Test
    void unaPeticionInvalidaDevuelveSoapFaultDeCliente() throws Exception {
        HttpResponse<String> respuesta = postSoap(SOBRE_INVALIDO, token("ADMIN"), null);

        assertThat(respuesta.statusCode()).isEqualTo(500);
        assertThat(respuesta.body()).contains("Solicitud de factura invalida");
        assertThat(respuesta.body())
                .contains("detalle")
                .contains("ruc debe tener exactamente 11 digitos");
    }

    // --- WSDL --------------------------------------------------------------

    @Test
    void elWsdlSePublicaConSufijoWsdl() throws Exception {
        HttpResponse<String> respuesta = get("/ws/facturacion.wsdl", token("ADMIN"));

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(respuesta.body())
                .contains("FacturaRequest")
                .contains("FacturaResponse")
                .contains("http://techretail.com/facturacion");
    }

    @Test
    void elWsdlTambienSePublicaConElParametroWsdl() throws Exception {
        HttpResponse<String> respuesta = get("/ws/facturacion?wsdl", token("ADMIN"));

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(respuesta.body()).contains("FacturaRequest");
    }

    @Test
    void elWsdlNoEsPublico() throws Exception {
        HttpResponse<String> respuesta = get("/ws/facturacion.wsdl", null);

        assertThat(respuesta.statusCode()).isEqualTo(401);
    }

    // --- Utilidades --------------------------------------------------------

    private HttpResponse<String> postSoap(String cuerpo, String autorizacion, String claveServicio)
            throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base() + "/ws/facturacion"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "text/xml; charset=UTF-8")
                .header("SOAPAction", "\"\"")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo));
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }
        if (claveServicio != null) {
            peticion.header("X-Service-Key", claveServicio);
        }
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String ruta, String autorizacion) throws Exception {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(base() + ruta))
                .timeout(Duration.ofSeconds(10))
                .GET();
        if (autorizacion != null) {
            peticion.header("Authorization", autorizacion);
        }
        return http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String base() {
        return "http://localhost:" + puerto;
    }

    private String token(String rol) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 5);
    }
}
