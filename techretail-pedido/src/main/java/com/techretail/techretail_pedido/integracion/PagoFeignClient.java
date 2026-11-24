package com.techretail.techretail_pedido.integracion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(
        name = "pagoClient",
        url = "${techretail.servicios.pagos-url}",
        configuration = InternalServiceFeignConfig.class)
public interface PagoFeignClient {

    @PostMapping("/internal/pagos")
    PagoRemoto registrarPago(
            @RequestBody PagoRemotoRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey);

    record PagoRemotoRequest(
            Long idPedido,
            Long idCliente,
            BigDecimal monto,
            String metodo,
            String numeroTarjeta,
            String titular,
            String vencimiento,
            String cvv) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PagoRemoto(
            Long id,
            Long idPedido,
            String estado,
            BigDecimal monto,
            String referencia,
            String ultimos4) {
    }
}
