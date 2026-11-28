package com.techretail.techretail_facturacion_sunat.facturacion;

import javax.xml.namespace.QName;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.server.endpoint.SoapFaultMappingExceptionResolver;

/**
 * Agrega al SOAP Fault el detalle del campo invalido.
 *
 * <p>La razon del fault es estable ({@code Solicitud de factura invalida})
 * porque el mapeo declarativo no admite texto dinamico; el mensaje concreto
 * viaja en {@code <fac:detalle>} del fault detail, que es donde un cliente SOAP
 * espera los datos especificos.</p>
 */
public class FacturacionFaultResolver extends SoapFaultMappingExceptionResolver {

    static final QName DETALLE = new QName(FacturacionEndpoint.NAMESPACE, "detalle");

    @Override
    protected void customizeFault(Object endpoint, Exception excepcion, SoapFault fault) {
        super.customizeFault(endpoint, excepcion, fault);
        String mensaje = excepcion.getMessage();
        if (mensaje == null || mensaje.isBlank()) {
            return;
        }
        var elemento = fault.addFaultDetail().addFaultDetailElement(DETALLE);
        elemento.addText(mensaje);
    }
}
