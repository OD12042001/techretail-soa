package com.techretail.techretail_pago.pago;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operaciones servicio-a-servicio para el orquestador (D3, P5).
 *
 * <p>Vive bajo {@code /internal/**}: {@code ServiceKeyFilter} exige
 * {@code X-Service-Key} y el gateway no enruta el prefijo. {@code POST} recibe
 * {@code idCliente} explicito para mantener la propiedad del pago sin reutilizar
 * el JWT del portador humano.</p>
 */
@RestController
@RequestMapping("/internal/pagos")
public class PagoInternoController {

    private static final String CABECERA_IDEMPOTENCIA = "Idempotency-Key";

    private final PagoService pagoService;

    public PagoInternoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @PostMapping
    public ResponseEntity<PagoResponse> registrar(
            @Valid @RequestBody PagoInternoRequest peticion,
            @RequestHeader(name = CABECERA_IDEMPOTENCIA, required = false) String claveIdempotencia) {
        PagoService.Registro registro = pagoService.registrar(
                peticion.aPagoRequest(), peticion.idCliente(), claveIdempotencia);
        HttpStatus estado = registro.existente() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(estado).body(registro.pago());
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
