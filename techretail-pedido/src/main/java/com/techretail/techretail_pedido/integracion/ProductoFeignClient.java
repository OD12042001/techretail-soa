package com.techretail.techretail_pedido.integracion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "productoClient",
        url = "${techretail.servicios.productos-url}",
        configuration = PublicServiceFeignConfig.class)
public interface ProductoFeignClient {

    @GetMapping("/api/productos/{id}")
    ProductoRemoto obtenerProducto(@PathVariable("id") Long id);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductoRemoto(
            Long id,
            String nombre,
            BigDecimal precio,
            boolean disponible) {
    }
}
