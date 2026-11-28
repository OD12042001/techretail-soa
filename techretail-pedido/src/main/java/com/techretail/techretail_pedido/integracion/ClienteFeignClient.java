package com.techretail.techretail_pedido.integracion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "clienteClient",
        url = "${techretail.servicios.clientes-url}",
        configuration = InternalServiceFeignConfig.class)
public interface ClienteFeignClient {

    @GetMapping("/internal/clientes/{id}")
    ClienteRemoto obtenerCliente(@PathVariable("id") Long id);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ClienteRemoto(
            Long idCliente,
            String nombres,
            String tipoDocumento,
            String numeroDocumento,
            String email,
            String estado) {
    }
}
