package com.techretail.techretail_facturacion_sunat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.clientOrSenderFault;
import static org.springframework.ws.test.server.ResponseMatchers.noFault;
import static org.springframework.ws.test.server.ResponseMatchers.xpath;

import com.techretail.techretail_facturacion_sunat.facturacion.Factura;
import com.techretail.techretail_facturacion_sunat.facturacion.FacturaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.xml.transform.stream.StreamSource;
import java.io.StringReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.ws.test.server.MockWebServiceClient;

/**
 * Contrato SOAP de facturacion (D9): mock determinista de SUNAT, correlativo
 * {@code F001-########} y SOAP Fault de cliente para peticiones invalidas.
 */
@SpringBootTest
@ActiveProfiles("test")
class FacturacionEndpointTests {

    private static final String NS = "http://techretail.com/facturacion";
    private static final Map<String, String> NSMAP = Map.of("fac", NS);
    private static final String MOTIVO_FAULT = "Solicitud de factura invalida";

    @Autowired
    private ApplicationContext contexto;

    @Autowired
    private FacturaRepository facturas;

    private MockWebServiceClient cliente;

    @BeforeEach
    void preparar() {
        facturas.deleteAll();
        cliente = MockWebServiceClient.createClient(contexto);
    }

    @Test
    void emiteFacturaParaUnRucAceptado() {
        cliente.sendRequest(peticion("20123456780", "7000.00", "Pedido 1001", 1001L))
                .andExpect(noFault())
                .andExpect(xpath("/fac:FacturaResponse/fac:estado", NSMAP).evaluatesTo("EMITIDA"))
                .andExpect(xpath("/fac:FacturaResponse/fac:numeroFactura", NSMAP).exists())
                .andExpect(xpath("/fac:FacturaResponse/fac:fechaEmision", NSMAP)
                        .evaluatesTo(LocalDate.now().toString()));
    }

    @Test
    void rechazaLaFacturaCuandoElRucTerminaEn1() {
        cliente.sendRequest(peticion("20123456781", "150.50", "Pedido 1002", 1002L))
                .andExpect(noFault())
                .andExpect(xpath("/fac:FacturaResponse/fac:estado", NSMAP).evaluatesTo("RECHAZADA"));
    }

    @Test
    void cualquierOtroRucSeEmite() {
        cliente.sendRequest(peticion("20999999999", "10.00", "Pedido 1003", 1003L))
                .andExpect(noFault())
                .andExpect(xpath("/fac:FacturaResponse/fac:estado", NSMAP).evaluatesTo("EMITIDA"));
    }

    @Test
    void persisteLaFacturaConSuPedidoYNumeroCorrelativo() {
        cliente.sendRequest(peticion("20123456780", "7000.00", "Pedido 1004", 1004L))
                .andExpect(noFault());

        Factura guardada = unicaFactura();
        assertThat(guardada.getIdPedido()).isEqualTo(1004L);
        assertThat(guardada.getRuc()).isEqualTo("20123456780");
        assertThat(guardada.getMonto()).isEqualByComparingTo("7000.00");
        assertThat(guardada.getDescripcion()).isEqualTo("Pedido 1004");
        assertThat(guardada.getEstado()).isEqualTo(Factura.EMITIDA);
        assertThat(guardada.getFechaEmision()).isEqualTo(LocalDate.now());
        assertThat(guardada.getNumeroFactura())
                .matches("F001-\\d{8}")
                .isEqualTo("F001-%08d".formatted(guardada.getId()));
    }

    @Test
    void elNumeroDeFacturaEsCorrelativoYUnico() {
        cliente.sendRequest(peticion("20123456780", "10.00", "Pedido 1005", 1005L)).andExpect(noFault());
        cliente.sendRequest(peticion("20123456780", "20.00", "Pedido 1006", 1006L)).andExpect(noFault());

        List<Factura> guardadas = facturas.findAll();
        assertThat(guardadas).hasSize(2);
        assertThat(guardadas).extracting(Factura::getNumeroFactura).doesNotHaveDuplicates();
        for (Factura factura : guardadas) {
            assertThat(factura.getNumeroFactura()).isEqualTo("F001-%08d".formatted(factura.getId()));
        }
    }

    @Test
    void elIdPedidoEsOpcional() {
        cliente.sendRequest(peticion("20123456780", "99.90", "Venta mostrador", null))
                .andExpect(noFault())
                .andExpect(xpath("/fac:FacturaResponse/fac:estado", NSMAP).evaluatesTo("EMITIDA"));

        assertThat(unicaFactura().getIdPedido()).isNull();
    }

    @Test
    void unRucDeMenosDeOnceDigitosDevuelveSoapFault() {
        cliente.sendRequest(peticion("2012345678", "100.00", "Pedido 1007", 1007L))
                .andExpect(clientOrSenderFault(MOTIVO_FAULT));

        assertThat(facturas.count()).isZero();
    }

    @Test
    void unRucConLetrasDevuelveSoapFault() {
        cliente.sendRequest(peticion("2012345678A", "100.00", "Pedido 1008", 1008L))
                .andExpect(clientOrSenderFault(MOTIVO_FAULT));

        assertThat(facturas.count()).isZero();
    }

    @Test
    void unMontoNoPositivoDevuelveSoapFault() {
        cliente.sendRequest(peticion("20123456780", "0.00", "Pedido 1009", 1009L))
                .andExpect(clientOrSenderFault(MOTIVO_FAULT));

        assertThat(facturas.count()).isZero();
    }

    @Test
    void unaDescripcionVaciaDevuelveSoapFault() {
        cliente.sendRequest(peticion("20123456780", "10.00", "   ", 1010L))
                .andExpect(clientOrSenderFault(MOTIVO_FAULT));

        assertThat(facturas.count()).isZero();
    }

    private Factura unicaFactura() {
        List<Factura> todas = facturas.findAll();
        assertThat(todas).hasSize(1);
        return todas.getFirst();
    }

    private static org.springframework.ws.test.server.RequestCreator peticion(
            String ruc, String monto, String descripcion, Long idPedido) {
        String xml = """
                <fac:FacturaRequest xmlns:fac="http://techretail.com/facturacion">
                    <fac:ruc>%s</fac:ruc>
                    <fac:monto>%s</fac:monto>
                    <fac:descripcion>%s</fac:descripcion>
                    %s
                </fac:FacturaRequest>
                """.formatted(ruc, monto, descripcion,
                idPedido == null ? "" : "<fac:idPedido>" + idPedido + "</fac:idPedido>");
        return withPayload(new StreamSource(new StringReader(xml)));
    }
}
