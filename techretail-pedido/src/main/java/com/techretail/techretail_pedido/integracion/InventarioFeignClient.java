package com.techretail.techretail_pedido.integracion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "inventarioClient",
        url = "${techretail.servicios.inventario-url}",
        configuration = InternalServiceFeignConfig.class)
public interface InventarioFeignClient {

    @PostMapping("/internal/inventario/reservas")
    ReservaRemota reservar(@RequestBody ReservaRemotaRequest request);

    @PostMapping("/internal/inventario/reservas/{id}/confirmar")
    ReservaRemota confirmar(@PathVariable("id") Long idReserva);

    @PostMapping("/internal/inventario/reservas/{id}/liberar")
    ReservaRemota liberar(@PathVariable("id") Long idReserva);

    record ReservaRemotaRequest(Long idPedido, List<ItemReservaRemota> items) {
    }

    record ItemReservaRemota(Long idProducto, Long idTienda, Integer cantidad) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ReservaRemota(Long idReserva, Long idPedido, String estado) {
    }
}
