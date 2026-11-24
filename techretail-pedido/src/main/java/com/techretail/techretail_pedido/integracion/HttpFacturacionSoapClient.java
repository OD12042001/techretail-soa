package com.techretail.techretail_pedido.integracion;

import java.io.StringReader;
import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Cliente SOAP 1.1 sobre HTTP hacia {@code /ws/facturacion} autenticado con
 * {@code X-Service-Key} (D3, D9).
 *
 * <p>Construye el sobre XML del contrato congelado y parsea la respuesta con
 * proteccion explicita contra XXE.</p>
 */
@Component
public class HttpFacturacionSoapClient implements FacturacionSoapClient {

    private static final String NS_SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String NS_FACTURACION = "http://techretail.com/facturacion";
    private static final MediaType TEXT_XML_UTF8 =
            new MediaType("text", "xml", StandardCharsets.UTF_8);

    private final RestClient restClient;
    private final String serviceKey;

    @Autowired
    public HttpFacturacionSoapClient(
            @Value("${techretail.servicios.facturacion-url}") String facturacionUrl,
            @Value("${techretail.internal.service-key}") String serviceKey) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder()
                .baseUrl(facturacionUrl)
                .requestFactory(requestFactory)
                .build();
        this.serviceKey = serviceKey;
    }

    public HttpFacturacionSoapClient(RestClient restClient, String serviceKey) {
        this.restClient = restClient;
        this.serviceKey = serviceKey;
    }

    @Override
    public ResultadoFactura emitirFactura(Long idPedido, String ruc, BigDecimal monto, String descripcion) {
        String xmlSolicitud = construirSobreSoap(idPedido, ruc, monto, descripcion);
        String xmlRespuesta;
        try {
            xmlRespuesta = restClient.post()
                    .uri("/ws/facturacion")
                    .contentType(TEXT_XML_UTF8)
                    .accept(MediaType.TEXT_XML, MediaType.APPLICATION_XML)
                    .header("SOAPAction", "\"\"")
                    .header(InternalServiceFeignConfig.CABECERA_SERVICE_KEY, serviceKey)
                    .body(xmlSolicitud)
                    .retrieve()
                    .onStatus(status -> status.isError(), (req, res) -> {
                        String cuerpo = new String(res.getBody().readNBytes(2048), StandardCharsets.UTF_8);
                        if (cuerpo.contains("Fault")) {
                            throw new FacturacionException(extraerMensajeFault(cuerpo));
                        }
                        throw new FacturacionException(
                                "Facturacion SOAP respondio HTTP " + res.getStatusCode().value());
                    })
                    .body(String.class);
        } catch (FacturacionException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new FacturacionException("No se pudo conectar con Facturacion SOAP", ex);
        }

        return parsearRespuesta(xmlRespuesta);
    }

    static String construirSobreSoap(Long idPedido, String ruc, BigDecimal monto, String descripcion) {
        String nodoPedido = idPedido != null ? "<fac:idPedido>" + idPedido + "</fac:idPedido>" : "";
        return """
                <soapenv:Envelope xmlns:soapenv="%s" xmlns:fac="%s">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <fac:FacturaRequest>
                      <fac:ruc>%s</fac:ruc>
                      <fac:monto>%s</fac:monto>
                      <fac:descripcion>%s</fac:descripcion>
                      %s
                    </fac:FacturaRequest>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(
                NS_SOAP,
                NS_FACTURACION,
                escaparXml(ruc),
                monto.toPlainString(),
                escaparXml(descripcion),
                nodoPedido);
    }

    static ResultadoFactura parsearRespuesta(String xml) {
        if (xml == null || xml.isBlank()) {
            throw new FacturacionException("Respuesta SOAP vacia desde Facturacion");
        }
        try {
            Document doc = parsearXmlSeguro(xml);
            NodeList faults = doc.getElementsByTagNameNS(NS_SOAP, "Fault");
            if (faults.getLength() > 0) {
                String faultString = primerTextoLocal(doc, "faultstring");
                throw new FacturacionException(
                        faultString.isBlank() ? "SOAP Fault recibido desde Facturacion" : faultString);
            }

            String numeroFactura = primerTextoNs(doc, NS_FACTURACION, "numeroFactura");
            String estado = primerTextoNs(doc, NS_FACTURACION, "estado");
            String fechaEmision = primerTextoNs(doc, NS_FACTURACION, "fechaEmision");

            if (numeroFactura.isBlank() || estado.isBlank()) {
                throw new FacturacionException("FacturaResponse incompleta desde Facturacion");
            }
            return new ResultadoFactura(numeroFactura, estado, fechaEmision);
        } catch (FacturacionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new FacturacionException("Respuesta XML invalida desde Facturacion", ex);
        }
    }

    private static String extraerMensajeFault(String xml) {
        try {
            Document doc = parsearXmlSeguro(xml);
            String faultString = primerTextoLocal(doc, "faultstring");
            return faultString.isBlank() ? "SOAP Fault desde Facturacion" : faultString;
        } catch (Exception ex) {
            return "SOAP Fault desde Facturacion";
        }
    }

    private static Document parsearXmlSeguro(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static String primerTextoNs(Document doc, String ns, String localName) {
        NodeList nodes = doc.getElementsByTagNameNS(ns, localName);
        if (nodes.getLength() == 0 || nodes.item(0) == null) {
            return "";
        }
        String text = nodes.item(0).getTextContent();
        return text == null ? "" : text.trim();
    }

    private static String primerTextoLocal(Document doc, String tagName) {
        NodeList nodes = doc.getElementsByTagName(tagName);
        if (nodes.getLength() == 0 || nodes.item(0) == null) {
            return "";
        }
        String text = nodes.item(0).getTextContent();
        return text == null ? "" : text.trim();
    }

    private static String escaparXml(String valor) {
        if (valor == null) {
            return "";
        }
        return valor
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
