package com.techretail.techretail_facturacion_sunat.facturacion;

import com.techretail.facturacion.FacturaRequest;
import com.techretail.facturacion.FacturaResponse;
import java.time.LocalDate;
import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

/**
 * Endpoint SOAP contract-first de facturacion (D9).
 *
 * <p>El XSD manda: {@code FacturaRequest} entra y {@code FacturaResponse} sale,
 * ambos en el namespace {@code http://techretail.com/facturacion}.</p>
 */
@Endpoint
public class FacturacionEndpoint {

    public static final String NAMESPACE = "http://techretail.com/facturacion";

    private final FacturaService facturaService;

    public FacturacionEndpoint(FacturaService facturaService) {
        this.facturaService = facturaService;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "FacturaRequest")
    @ResponsePayload
    public FacturaResponse emitir(@RequestPayload FacturaRequest peticion) {
        Factura factura = facturaService.emitir(peticion);

        FacturaResponse respuesta = new FacturaResponse();
        respuesta.setNumeroFactura(factura.getNumeroFactura());
        respuesta.setEstado(factura.getEstado());
        respuesta.setFechaEmision(aXmlGregorianCalendar(factura.getFechaEmision()));
        return respuesta;
    }

    private static XMLGregorianCalendar aXmlGregorianCalendar(LocalDate fecha) {
        try {
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(fecha.toString());
        } catch (DatatypeConfigurationException excepcion) {
            throw new IllegalStateException("No se pudo construir la fecha de emision", excepcion);
        }
    }
}
