package com.techretail.techretail_gateway.facturacion;

import com.techretail.techretail_gateway.error.GatewayNegocioException;
import com.techretail.techretail_gateway.security.ServiceKeyFilter;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Mediador de protocolo JSON <-> SOAP 1.1 del ESB hacia
 * {@code techretail-facturacion-sunat} (D2, D3, D9, P6).
 *
 * <p>Invoca {@code /ws/facturacion} con {@code X-Service-Key}, parsea el XML con
 * proteccion explicita contra XXE y traduce SOAP Faults o errores aguas abajo a
 * codigos HTTP claros ({@code 400} para fault de cliente, {@code 502} para
 * indisponibilidad o respuesta SOAP invalida).</p>
 */
@Component
public class FacturacionSoapFacadeClient {

    private static final String NS_SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final String NS_FACTURACION = "http://techretail.com/facturacion";
    private static final MediaType TEXT_XML_UTF8 =
            new MediaType("text", "xml", StandardCharsets.UTF_8);

    private final RestClient restClient;
    private final String serviceKey;

    @Autowired
    public FacturacionSoapFacadeClient(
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

    public FacturacionSoapFacadeClient(RestClient restClient, String serviceKey) {
        this.restClient = restClient;
        this.serviceKey = serviceKey;
    }

    public BoletaFacturacionResponse emitirBoleta(BoletaFacturacionRequest peticion) {
        validarSinCaracterNulo(peticion.ruc(), "ruc");
        validarSinCaracterNulo(peticion.descripcion(), "descripcion");

        String ruc = peticion.ruc().trim();
        BigDecimal monto = peticion.monto().setScale(2, RoundingMode.HALF_UP);
        String descripcion = peticion.descripcion().trim();
        String xmlSolicitud = construirSobreSoap(peticion.idPedido(), ruc, monto, descripcion);

        String xmlRespuesta;
        try {
            xmlRespuesta = restClient.post()
                    .uri("/ws/facturacion")
                    .contentType(TEXT_XML_UTF8)
                    .accept(MediaType.TEXT_XML, MediaType.APPLICATION_XML)
                    .header("SOAPAction", "\"\"")
                    .header(ServiceKeyFilter.CABECERA_SERVICE_KEY, serviceKey)
                    .body(xmlSolicitud)
                    .retrieve()
                    .onStatus(status -> status.isError(), (req, res) -> {
                        String cuerpo = new String(res.getBody().readNBytes(4096), StandardCharsets.UTF_8);
                        if (cuerpo.contains("Fault")) {
                            throw traducirSoapFault(cuerpo);
                        }
                        throw new GatewayNegocioException(
                                HttpStatus.BAD_GATEWAY,
                                "Facturacion SOAP respondio HTTP " + res.getStatusCode().value());
                    })
                    .body(String.class);
        } catch (GatewayNegocioException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_GATEWAY,
                    "Servicio Facturacion SOAP no disponible");
        }

        ResultadoSoap resultado = parsearRespuesta(xmlRespuesta);
        return new BoletaFacturacionResponse(
                resultado.numeroFactura(),
                resultado.estado(),
                resultado.fechaEmision(),
                ruc,
                monto,
                peticion.idPedido());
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

    static ResultadoSoap parsearRespuesta(String xml) {
        if (xml == null || xml.isBlank()) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta SOAP vacia desde Facturacion");
        }
        final Document doc;
        try {
            doc = parsearXmlSeguro(xml);
        } catch (Exception ex) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta XML invalida desde Facturacion");
        }

        NodeList faults = doc.getElementsByTagNameNS(NS_SOAP, "Fault");
        if (faults.getLength() > 0) {
            throw traducirSoapFaultDesdeDocumento(doc);
        }

        String numeroFactura = primerTextoNs(doc, NS_FACTURACION, "numeroFactura");
        String estado = primerTextoNs(doc, NS_FACTURACION, "estado");
        String fechaEmision = primerTextoNs(doc, NS_FACTURACION, "fechaEmision");

        if (numeroFactura.isBlank() || estado.isBlank()) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_GATEWAY,
                    "FacturaResponse incompleta desde Facturacion");
        }
        return new ResultadoSoap(numeroFactura, estado, fechaEmision);
    }

    private static GatewayNegocioException traducirSoapFault(String xml) {
        try {
            Document doc = parsearXmlSeguro(xml);
            return traducirSoapFaultDesdeDocumento(doc);
        } catch (GatewayNegocioException ex) {
            throw ex;
        } catch (Exception ex) {
            return new GatewayNegocioException(
                    HttpStatus.BAD_GATEWAY,
                    "SOAP Fault recibido desde Facturacion");
        }
    }

    private static GatewayNegocioException traducirSoapFaultDesdeDocumento(Document doc) {
        String faultCode = primerTextoLocal(doc, "faultcode");
        String faultString = primerTextoLocal(doc, "faultstring");
        String detalle = primerTextoNs(doc, NS_FACTURACION, "detalle");

        String mensaje = !detalle.isBlank()
                ? (faultString.isBlank() ? detalle : faultString + ": " + detalle)
                : (faultString.isBlank() ? "SOAP Fault recibido desde Facturacion" : faultString);

        boolean esFaultCliente = faultCode.toLowerCase().contains("client");
        HttpStatus status = esFaultCliente ? HttpStatus.BAD_REQUEST : HttpStatus.BAD_GATEWAY;
        return new GatewayNegocioException(status, mensaje);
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

    private static void validarSinCaracterNulo(String valor, String campo) {
        if (valor != null && valor.indexOf('\0') >= 0) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    campo + " contiene caracteres nulos no permitidos");
        }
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

    record ResultadoSoap(String numeroFactura, String estado, String fechaEmision) {
    }
}
