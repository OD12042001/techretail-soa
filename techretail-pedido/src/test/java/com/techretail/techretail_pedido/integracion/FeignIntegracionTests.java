package com.techretail.techretail_pedido.integracion;

import static org.assertj.core.api.Assertions.assertThat;

import feign.Request;
import feign.Request.HttpMethod;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del interceptor {@code X-Service-Key} y {@link FeignErrorDecoder}.
 */
class FeignIntegracionTests {

    @Test
    void elInterceptorInternoInyectaLaCabeceraServiceKey() {
        InternalServiceFeignConfig config = new InternalServiceFeignConfig();
        RequestInterceptor interceptor = config.serviceKeyRequestInterceptor("mi-service-key");

        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers())
                .containsKey("X-Service-Key")
                .extractingByKey("X-Service-Key")
                .satisfies(valores -> assertThat(valores).containsExactly("mi-service-key"));
    }

    @Test
    void elErrorDecoderConservaCodigoHttpYCuerpoDeConflictoDeStock() {
        FeignErrorDecoder decoder = new FeignErrorDecoder();
        Request req = Request.create(
                HttpMethod.POST,
                "http://localhost:8085/internal/inventario/reservas",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null);
        String cuerpo = "{\"status\":409,\"error\":\"Conflict\",\"message\":\"STOCK_INSUFICIENTE: [10]\"}";
        Response res = Response.builder()
                .status(409)
                .reason("Conflict")
                .request(req)
                .headers(Collections.emptyMap())
                .body(cuerpo, StandardCharsets.UTF_8)
                .build();

        Exception ex = decoder.decode("InventarioFeignClient#reservar(ReservaRemotaRequest)", res);

        assertThat(ex).isInstanceOf(IntegracionException.class);
        IntegracionException integracion = (IntegracionException) ex;
        assertThat(integracion.getServicio()).isEqualTo("InventarioFeignClient");
        assertThat(integracion.getCodigoHttp()).isEqualTo(409);
        assertThat(integracion.getMessage()).contains("STOCK_INSUFICIENTE");
    }
}
