package com.techretail.techretail_gateway.facturacion;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fachada REST JSON <-> SOAP XML en el ESB para emision directa de comprobantes
 * por personal autorizado ({@code ADMIN}, {@code EMPLEADO}) (D2, D9, P6).
 *
 * <p>No colisiona con el pass-through SOAP {@code /ws/facturacion}.</p>
 */
@RestController
@RequestMapping("/api/facturacion")
public class FacturacionFacadeController {

    private final FacturacionSoapFacadeClient soapFacadeClient;

    public FacturacionFacadeController(FacturacionSoapFacadeClient soapFacadeClient) {
        this.soapFacadeClient = soapFacadeClient;
    }

    @PostMapping("/boletas")
    public BoletaFacturacionResponse emitirBoleta(@Valid @RequestBody BoletaFacturacionRequest peticion) {
        return soapFacadeClient.emitirBoleta(peticion);
    }
}
