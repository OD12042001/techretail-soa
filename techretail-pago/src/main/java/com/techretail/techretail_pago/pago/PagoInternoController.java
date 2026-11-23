package com.techretail.techretail_pago.pago;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lectura servicio-a-servicio para el orquestador (D3, P5).
 *
 * <p>Vive bajo {@code /internal/**}: {@code ServiceKeyFilter} exige
 * {@code X-Service-Key} y el gateway no enruta el prefijo. Estas rutas no
 * aplican el claim {@code idCliente} porque no hay portador humano.</p>
 */
@RestController
@RequestMapping("/internal/pagos")
public class PagoInternoController {

    private final PagoService pagoService;

    public PagoInternoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @GetMapping("/{id}")
    public PagoResponse consultar(@PathVariable Long id) {
        return pagoService.consultarInterno(id);
    }

    @GetMapping("/pedido/{idPedido}")
    public List<PagoResponse> consultarPorPedido(@PathVariable Long idPedido) {
        return pagoService.consultarPorPedidoInterno(idPedido);
    }
}
