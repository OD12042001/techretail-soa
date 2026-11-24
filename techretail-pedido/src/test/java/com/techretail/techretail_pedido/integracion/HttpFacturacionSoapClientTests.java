package com.techretail.techretail_pedido.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.techretail.techretail_pedido.integracion.FacturacionSoapClient.ResultadoFactura;
import java.math.BigDecimal;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * Pruebas unitarias del cliente SOAP sin red real usando {@link MockRestServiceServer}.
 */
class HttpFacturacionSoapClientTests {

    private MockRestServiceServer server;
    private HttpFacturacionSoapClient soapClient;

    @BeforeEach
    void configurar() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://facturacion.local:8087");
        server = MockRestServiceServer.bindTo(builder).build();
        soapClient = new HttpFacturacionSoapClient(builder.build(), "clave-interna-test");
    }

    @Test
    void enviaSobreSoapConServiceKeyYParseaFacturaEmitida() {
        String xmlRespuesta = """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body>
                    <ns2:FacturaResponse xmlns:ns2="http://techretail.com/facturacion">
                      <ns2:numeroFactura>F001-00000042</ns2:numeroFactura>
                      <ns2:estado>EMITIDA</ns2:estado>
                      <ns2:fechaEmision>2026-11-23</ns2:fechaEmision>
                    </ns2:FacturaResponse>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """;

        server.expect(requestTo("http://facturacion.local:8087/ws/facturacion"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Service-Key", "clave-interna-test"))
                .andExpect(content().string(Matchers.containsString("<fac:ruc>20000000000</fac:ruc>")))
                .andExpect(content().string(Matchers.containsString("<fac:monto>7000.00</fac:monto>")))
                .andExpect(content().string(Matchers.containsString("<fac:idPedido>1001</fac:idPedido>")))
                .andRespond(withSuccess(xmlRespuesta, MediaType.TEXT_XML));

        ResultadoFactura resultado = soapClient.emitirFactura(
                1001L, "20000000000", new BigDecimal("7000.00"), "Pedido 1001");

        assertThat(resultado.numeroFactura()).isEqualTo("F001-00000042");
        assertThat(resultado.estado()).isEqualTo("EMITIDA");
        assertThat(resultado.fechaEmision()).isEqualTo("2026-11-23");
        server.verify();
    }

    @Test
    void traduceSoapFaultAFacturacionException() {
        String soapFault = """
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body>
                    <SOAP-ENV:Fault>
                      <faultcode>SOAP-ENV:Client</faultcode>
                      <faultstring>Solicitud de factura invalida</faultstring>
                    </SOAP-ENV:Fault>
                  </SOAP-ENV:Body>
                </SOAP-ENV:Envelope>
                """;

        server.expect(requestTo("http://facturacion.local:8087/ws/facturacion"))
                .andRespond(withServerError().body(soapFault).contentType(MediaType.TEXT_XML));

        assertThatThrownBy(() -> soapClient.emitirFactura(
                        1002L, "123", new BigDecimal("50.00"), "Pedido 1002"))
                .isInstanceOf(FacturacionException.class)
                .hasMessageContaining("Solicitud de factura invalida");
    }

    @Test
    void rechazaEntidadesExternasXxeEnRespuestaSoap() {
        String xmlConDoctype = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE foo [ <!ENTITY xxe "bloqueado"> ]>
                <SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
                  <SOAP-ENV:Body/>
                </SOAP-ENV:Envelope>
                """;

        assertThatThrownBy(() -> HttpFacturacionSoapClient.parsearRespuesta(xmlConDoctype))
                .isInstanceOf(FacturacionException.class);
    }
}
