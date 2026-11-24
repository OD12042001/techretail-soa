package com.techretail.techretail_pedido.pedido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.techretail.techretail_pedido.TokensDePrueba;
import com.techretail.techretail_pedido.integracion.ClienteFeignClient;
import com.techretail.techretail_pedido.integracion.ClienteFeignClient.ClienteRemoto;
import com.techretail.techretail_pedido.integracion.FacturacionException;
import com.techretail.techretail_pedido.integracion.FacturacionSoapClient;
import com.techretail.techretail_pedido.integracion.FacturacionSoapClient.ResultadoFactura;
import com.techretail.techretail_pedido.integracion.IntegracionException;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient.ReservaRemota;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient.ReservaRemotaRequest;
import com.techretail.techretail_pedido.integracion.PagoFeignClient;
import com.techretail.techretail_pedido.integracion.PagoFeignClient.PagoRemoto;
import com.techretail.techretail_pedido.integracion.PagoFeignClient.PagoRemotoRequest;
import com.techretail.techretail_pedido.integracion.ProductoFeignClient;
import com.techretail.techretail_pedido.integracion.ProductoFeignClient.ProductoRemoto;
import com.techretail.techretail_pedido.pedido.PedidoConfirmadoPublisher.EventoPedidoConfirmado;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Suite integral de la saga de compra, compensaciones, persistencia Flyway/H2,
 * devolucion y propiedad por {@code idCliente} sin Docker (P5).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoSagaControllerTests {

    private static final String TARJETA_OK = "4111111111110000";
    private static final String TARJETA_RECHAZADA = "4111111111110001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ClienteFeignClient clienteClient;

    @MockitoBean
    private ProductoFeignClient productoClient;

    @MockitoBean
    private InventarioFeignClient inventarioClient;

    @MockitoBean
    private PagoFeignClient pagoClient;

    @MockitoBean
    private FacturacionSoapClient facturacionSoapClient;

    @MockitoBean
    private PedidoConfirmadoPublisher pedidoConfirmadoPublisher;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    @BeforeEach
    void preparar() {
        pedidoRepository.deleteAll();
        reset(
                clienteClient,
                productoClient,
                inventarioClient,
                pagoClient,
                facturacionSoapClient,
                pedidoConfirmadoPublisher);
    }

    @AfterEach
    void limpiar() {
        pedidoRepository.deleteAll();
    }

    // --- 1. Camino feliz, calculo IGV (D4), RUC y evento ------------------

    @Test
    void caminoFelizCalculaIgvIncluidoUsaTiendaPorDefectoYPublicaPedidoConfirmado() throws Exception {
        configurarClienteDniActivo(42L);
        when(productoClient.obtenerProducto(10L))
                .thenReturn(new ProductoRemoto(10L, "Laptop Pro", new BigDecimal("3500.00"), true));
        when(productoClient.obtenerProducto(15L))
                .thenReturn(new ProductoRemoto(15L, "Mouse Optico", new BigDecimal("118.00"), true));
        when(inventarioClient.reservar(any(ReservaRemotaRequest.class)))
                .thenAnswer(inv -> {
                    ReservaRemotaRequest req = inv.getArgument(0);
                    return new ReservaRemota(9001L, req.idPedido(), "RESERVADO");
                });
        when(pagoClient.registrarPago(any(PagoRemotoRequest.class), anyString()))
                .thenAnswer(inv -> {
                    PagoRemotoRequest req = inv.getArgument(0);
                    return new PagoRemoto(501L, req.idPedido(), "APROBADO", req.monto(), "PAGO-501", "0000");
                });
        when(facturacionSoapClient.emitirFactura(anyLong(), anyString(), any(BigDecimal.class), anyString()))
                .thenReturn(new ResultadoFactura("F001-00000001", "EMITIDA", "2026-11-23"));

        // 2 * 3500.00 + 1 * 118.00 = 7118.00 -> subtotal = 7118/1.18 = 6032.20, igv = 1085.80
        String cuerpo = """
                {
                  "items": [
                    { "idProducto": 10, "cantidad": 2 },
                    { "idProducto": 15, "idTienda": 2, "cantidad": 1 }
                  ],
                  "metodoPago": "TARJETA",
                  "numeroTarjeta": "%s",
                  "marca": "VISA",
                  "cuotas": 3,
                  "cvv": "987"
                }
                """.formatted(TARJETA_OK);

        String json = mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCliente").value(42))
                .andExpect(jsonPath("$.estado").value("FACTURADO"))
                .andExpect(jsonPath("$.total").value(7118.00))
                .andExpect(jsonPath("$.subtotal").value(6032.20))
                .andExpect(jsonPath("$.baseImponible").value(6032.20))
                .andExpect(jsonPath("$.igv").value(1085.80))
                .andExpect(jsonPath("$.idReserva").value(9001))
                .andExpect(jsonPath("$.idPago").value(501))
                .andExpect(jsonPath("$.referenciaPago").value("PAGO-501"))
                .andExpect(jsonPath("$.ultimos4").value("0000"))
                .andExpect(jsonPath("$.rucFacturacion").value("20000000000"))
                .andExpect(jsonPath("$.numeroFactura").value("F001-00000001"))
                .andExpect(jsonPath("$.items[0].idTienda").value(1))
                .andExpect(jsonPath("$.items[0].nombre").value("Laptop Pro"))
                .andExpect(jsonPath("$.items[1].idTienda").value(2))
                .andReturn().getResponse().getContentAsString();

        assertThat(json).doesNotContain(TARJETA_OK).doesNotContain("987");

        Long idPedido = extraerId(json);

        ArgumentCaptor<ReservaRemotaRequest> captorReserva =
                ArgumentCaptor.forClass(ReservaRemotaRequest.class);
        verify(inventarioClient).reservar(captorReserva.capture());
        assertThat(captorReserva.getValue().items()).hasSize(2);
        assertThat(captorReserva.getValue().items().get(0).idTienda()).isEqualTo(1L);
        assertThat(captorReserva.getValue().items().get(1).idTienda()).isEqualTo(2L);

        verify(inventarioClient).confirmar(9001L);
        verify(inventarioClient, never()).liberar(anyLong());
        verify(facturacionSoapClient).emitirFactura(
                eq(idPedido), eq("20000000000"), eq(new BigDecimal("7118.00")), eq("Pedido " + idPedido));

        ArgumentCaptor<EventoPedidoConfirmado> captorEvento =
                ArgumentCaptor.forClass(EventoPedidoConfirmado.class);
        verify(pedidoConfirmadoPublisher).publicar(captorEvento.capture());
        assertThat(captorEvento.getValue().idPedido()).isEqualTo(idPedido);
        assertThat(captorEvento.getValue().idCliente()).isEqualTo(42L);
        assertThat(captorEvento.getValue().total()).isEqualByComparingTo("7118.00");
        assertThat(captorEvento.getValue().estado()).isEqualTo("FACTURADO");

        // Verificacion SQL directa sobre H2/Flyway V2
        Map<String, Object> fila = jdbcTemplate.queryForMap(
                "SELECT estado, id_reserva, id_pago, referencia_pago, ultimos4_tarjeta, numero_factura "
                        + "FROM pedidos WHERE id = ?",
                idPedido);
        assertThat(fila.get("estado")).isEqualTo("FACTURADO");
        assertThat(((Number) fila.get("id_reserva")).longValue()).isEqualTo(9001L);
        assertThat(((Number) fila.get("id_pago")).longValue()).isEqualTo(501L);
        assertThat(fila.get("referencia_pago")).isEqualTo("PAGO-501");
        assertThat(fila.get("ultimos4_tarjeta")).isEqualTo("0000");
        assertThat(fila.get("numero_factura")).isEqualTo("F001-00000001");
    }

    @Test
    void clienteConRucPropioUsaSuDocumentoYPermiteOverrideExplicito() throws Exception {
        when(clienteClient.obtenerCliente(50L)).thenReturn(new ClienteRemoto(
                50L, "Empresa Tech SAC", "RUC", "20555666770", "ventas@tech.pe", "ACTIVO"));
        configurarCatalogoBasico();
        configurarReservaPagoYFacturaExitosos();

        String sinRucExplicito = """
                {
                  "items": [{ "idProducto": 10, "cantidad": 1 }],
                  "pago": { "numeroTarjeta": "%s", "marca": "MASTERCARD", "cuotas": 1 }
                }
                """.formatted(TARJETA_OK);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(50L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinRucExplicito))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rucFacturacion").value("20555666770"));

        String conRucExplicito = """
                {
                  "items": [{ "idProducto": 10, "cantidad": 1 }],
                  "ruc": "20999888770",
                  "numeroTarjeta": "%s"
                }
                """.formatted(TARJETA_OK);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(50L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conRucExplicito))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rucFacturacion").value("20999888770"));
    }

    @Test
    void repetirIdempotencyKeyDevuelveElMismoPedidoSinReejecutarLaSaga() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        configurarReservaPagoYFacturaExitosos();

        String cuerpo = pedidoSimpleJson(TARJETA_OK);

        String primero = mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .header("Idempotency-Key", "idem-pedido-42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long idOriginal = extraerId(primero);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .header("Idempotency-Key", "idem-pedido-42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idOriginal));

        verify(inventarioClient, times(1)).reservar(any());
        verify(pagoClient, times(1)).registrarPago(any(), anyString());

        // Otro cliente que intente reutilizar la misma clave recibe 409
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(99L))
                        .header("Idempotency-Key", "idem-pedido-42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict());
    }

    // --- 2. Fallos de validacion previa y compensaciones de la saga --------

    @Test
    void clienteInexistenteDevuelve404EInactivoDevuelve409SinReservar() throws Exception {
        when(clienteClient.obtenerCliente(404L))
                .thenThrow(new IntegracionException("ClienteFeignClient", 404, "Cliente no encontrado"));

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(404L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        when(clienteClient.obtenerCliente(405L)).thenReturn(new ClienteRemoto(
                405L, "Cliente Inactivo", "DNI", "70000001", "inactivo@email.com", "INACTIVO"));

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(405L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        verify(inventarioClient, never()).reservar(any());
        verify(pagoClient, never()).registrarPago(any(), anyString());
    }

    @Test
    void productoInexistenteDevuelve404YNoDisponibleDevuelve409() throws Exception {
        configurarClienteDniActivo(42L);
        when(productoClient.obtenerProducto(999L))
                .thenThrow(new IntegracionException("ProductoFeignClient", 404, "Producto no encontrado"));

        String inexistente = """
                { "items": [{ "idProducto": 999, "cantidad": 1 }], "numeroTarjeta": "%s" }
                """.formatted(TARJETA_OK);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inexistente))
                .andExpect(status().isNotFound());

        when(productoClient.obtenerProducto(998L))
                .thenReturn(new ProductoRemoto(998L, "Descontinuado", new BigDecimal("100.00"), false));

        String noDisponible = """
                { "items": [{ "idProducto": 998, "cantidad": 1 }], "numeroTarjeta": "%s" }
                """.formatted(TARJETA_OK);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noDisponible))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("PRODUCTO_NO_DISPONIBLE")));

        verify(inventarioClient, never()).reservar(any());
        verify(pagoClient, never()).registrarPago(any(), anyString());
    }

    @Test
    void stockInsuficienteDevuelve409MarcaPedidoCanceladoYNoCobra() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        when(inventarioClient.reservar(any()))
                .thenThrow(new IntegracionException(
                        "InventarioFeignClient",
                        409,
                        "STOCK_INSUFICIENTE: sin disponible para los productos [10]"));

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("STOCK_INSUFICIENTE")));

        verify(pagoClient, never()).registrarPago(any(), anyString());
        verify(facturacionSoapClient, never()).emitirFactura(anyLong(), anyString(), any(), anyString());
        verify(pedidoConfirmadoPublisher, never()).publicar(any());

        assertThat(pedidoRepository.findAll())
                .hasSize(1)
                .first()
                .satisfies(p -> {
                    assertThat(p.getEstado()).isEqualTo("CANCELADO");
                    assertThat(p.getIdReserva()).isNull();
                });
    }

    @Test
    void pagoRechazadoCompensaLiberandoReservaYDejaPedidoEnPagoRechazado() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        when(inventarioClient.reservar(any()))
                .thenAnswer(inv -> new ReservaRemota(9050L, ((ReservaRemotaRequest) inv.getArgument(0)).idPedido(), "RESERVADO"));
        when(pagoClient.registrarPago(any(), anyString()))
                .thenAnswer(inv -> {
                    PagoRemotoRequest req = inv.getArgument(0);
                    return new PagoRemoto(601L, req.idPedido(), "RECHAZADO", req.monto(), "PAGO-601", "0001");
                });

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_RECHAZADA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PAGO_RECHAZADO"))
                .andExpect(jsonPath("$.idReserva").value(9050))
                .andExpect(jsonPath("$.idPago").value(601))
                .andExpect(jsonPath("$.ultimos4").value("0001"))
                .andExpect(jsonPath("$.numeroFactura").isEmpty());

        verify(inventarioClient).liberar(9050L);
        verify(inventarioClient, never()).confirmar(anyLong());
        verify(facturacionSoapClient, never()).emitirFactura(anyLong(), anyString(), any(), anyString());
        verify(pedidoConfirmadoPublisher, never()).publicar(any());
    }

    @Test
    void falloTecnicoEnServicioDePagoTambienCompensaLiberandoReserva() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        when(inventarioClient.reservar(any()))
                .thenAnswer(inv -> new ReservaRemota(9051L, ((ReservaRemotaRequest) inv.getArgument(0)).idPedido(), "RESERVADO"));
        when(pagoClient.registrarPago(any(), anyString()))
                .thenThrow(new IntegracionException("PagoFeignClient", 503, "Timeout en pasarela"));

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PAGO_RECHAZADO"));

        verify(inventarioClient).liberar(9051L);
        verify(inventarioClient, never()).confirmar(anyLong());
    }

    @Test
    void falloSoapOSunatRechazadaConservaPagoYStockYMarcaFacturacionPendiente() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        when(inventarioClient.reservar(any()))
                .thenAnswer(inv -> new ReservaRemota(9060L, ((ReservaRemotaRequest) inv.getArgument(0)).idPedido(), "RESERVADO"));
        when(pagoClient.registrarPago(any(), anyString()))
                .thenAnswer(inv -> {
                    PagoRemotoRequest req = inv.getArgument(0);
                    return new PagoRemoto(701L, req.idPedido(), "APROBADO", req.monto(), "PAGO-701", "0000");
                });
        when(facturacionSoapClient.emitirFactura(anyLong(), anyString(), any(), anyString()))
                .thenThrow(new FacturacionException("Servicio SOAP caido"));

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("FACTURACION_PENDIENTE"))
                .andExpect(jsonPath("$.idPago").value(701))
                .andExpect(jsonPath("$.idReserva").value(9060))
                .andExpect(jsonPath("$.numeroFactura").isEmpty());

        verify(inventarioClient).confirmar(9060L);
        verify(inventarioClient, never()).liberar(anyLong());
        verify(pedidoConfirmadoPublisher, never()).publicar(any());

        // Caso 2: SUNAT devuelve estado RECHAZADA (por ejemplo RUC terminado en 1)
        doReturn(new ResultadoFactura("F001-00000088", "RECHAZADA", "2026-11-23"))
                .when(facturacionSoapClient)
                .emitirFactura(anyLong(), anyString(), any(), anyString());

        String conRucRechazado = """
                {
                  "items": [{ "idProducto": 10, "cantidad": 1 }],
                  "ruc": "20123456781",
                  "numeroTarjeta": "%s"
                }
                """.formatted(TARJETA_OK);

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conRucRechazado))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("FACTURACION_PENDIENTE"))
                .andExpect(jsonPath("$.numeroFactura").value("F001-00000088"));
    }

    // --- 3. Devolucion (Proceso 2, D11) y cambio administrativo -----------

    @Test
    void devolucionTransicionaDesdeFacturadoADevueltoEsIdempotenteYRechazaOtrosEstados() throws Exception {
        Long idFacturado = crearPedidoFacturado(42L);

        // Otro cliente no puede devolver un pedido ajeno
        mockMvc.perform(post("/api/pedidos/{id}/devolucion", idFacturado)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(99L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Intento ajeno\"}"))
                .andExpect(status().isForbidden());

        // El propio cliente solicita devolucion -> DEVUELTO
        mockMvc.perform(post("/api/pedidos/{id}/devolucion", idFacturado)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Equipo con falla de fabrica\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"))
                .andExpect(jsonPath("$.motivoEstado").value("Equipo con falla de fabrica"));

        // Repetir devolucion es idempotente
        mockMvc.perform(post("/api/pedidos/{id}/devolucion", idFacturado)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"));

        // Un pedido en PAGO_RECHAZADO no admite devolucion -> 409
        when(pagoClient.registrarPago(any(), anyString()))
                .thenAnswer(inv -> {
                    PagoRemotoRequest req = inv.getArgument(0);
                    return new PagoRemoto(801L, req.idPedido(), "RECHAZADO", req.monto(), "PAGO-801", "0001");
                });
        String respRechazado = mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_RECHAZADA)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long idRechazado = extraerId(respRechazado);

        mockMvc.perform(post("/api/pedidos/{id}/devolucion", idRechazado)
                        .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void cambioEstadoExigeAdminOEmpleadoYValidaCatalogo() throws Exception {
        Long idPedido = crearPedidoFacturado(42L);

        // CLIENTE recibe 403
        mockMvc.perform(put("/api/pedidos/{id}/estado", idPedido)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CANCELADO\"}"))
                .andExpect(status().isForbidden());

        // Estado fuera del catalogo -> 400
        mockMvc.perform(put("/api/pedidos/{id}/estado", idPedido)
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"DESCONOCIDO\"}"))
                .andExpect(status().isBadRequest());

        // EMPLEADO actualiza estado valido -> 200
        mockMvc.perform(put("/api/pedidos/{id}/estado", idPedido)
                        .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"DEVUELTO\",\"motivo\":\"Gestion en tienda\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"))
                .andExpect(jsonPath("$.motivoEstado").value("Gestion en tienda"));
    }

    // --- 4. Propiedad por idCliente (D5) y validaciones -------------------

    @Test
    void listadoYConsultaAplicanPropiedadPorIdClienteYPermitenAdminYEmpleado() throws Exception {
        Long idCliente42 = crearPedidoFacturado(42L);
        Long idCliente77 = crearPedidoFacturado(77L);

        // CLIENTE 42 solo ve el suyo en GET /api/pedidos
        mockMvc.perform(get("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idCliente42));

        // CLIENTE 42 recibe 403 al consultar el pedido de 77
        mockMvc.perform(get("/api/pedidos/{id}", idCliente77)
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L)))
                .andExpect(status().isForbidden());

        // CLIENTE sin claim idCliente recibe 403
        mockMvc.perform(get("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", null)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, token("CLIENTE", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isForbidden());

        // CLIENTE 42 intentando crear pedido a nombre de 77 recibe 403
        String suplanta = """
                { "idCliente": 77, "items": [{ "idProducto": 10, "cantidad": 1 }], "numeroTarjeta": "%s" }
                """.formatted(TARJETA_OK);
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(suplanta))
                .andExpect(status().isForbidden());

        // ADMIN y EMPLEADO ven todos los pedidos
        mockMvc.perform(get("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/pedidos/{id}", idCliente77)
                        .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idCliente77));
    }

    @Test
    void adminPuedeCrearPedidoConIdClienteExplicitoYPeticionesInvalidasDevuelven400() throws Exception {
        configurarClienteDniActivo(42L);
        configurarCatalogoBasico();
        configurarReservaPagoYFacturaExitosos();

        // ADMIN sin idCliente -> 400
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isBadRequest());

        // ADMIN con idCliente explicito -> 201
        String adminOk = """
                { "idCliente": 42, "items": [{ "idProducto": 10, "cantidad": 1 }], "numeroTarjeta": "%s" }
                """.formatted(TARJETA_OK);
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, token("ADMIN", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminOk))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCliente").value(42));

        // Tarjeta ausente o RUC malformado -> 400
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"idProducto\":10,\"cantidad\":1}]}"))
                .andExpect(status().isBadRequest());

        String rucInvalido = """
                { "items": [{ "idProducto": 10, "cantidad": 1 }], "ruc": "123", "numeroTarjeta": "%s" }
                """.formatted(TARJETA_OK);
        mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(42L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rucInvalido))
                .andExpect(status().isBadRequest());
    }

    // --- Utilidades de prueba ---------------------------------------------

    private Long crearPedidoFacturado(Long idCliente) throws Exception {
        configurarClienteDniActivo(idCliente);
        configurarCatalogoBasico();
        configurarReservaPagoYFacturaExitosos();

        String respuesta = mockMvc.perform(post("/api/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, tokenCliente(idCliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoSimpleJson(TARJETA_OK)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("FACTURADO"))
                .andReturn().getResponse().getContentAsString();
        return extraerId(respuesta);
    }

    private void configurarClienteDniActivo(Long idCliente) {
        when(clienteClient.obtenerCliente(idCliente)).thenReturn(new ClienteRemoto(
                idCliente, "Maria Fernandez", "DNI", "70123456", "maria@email.com", "ACTIVO"));
    }

    private void configurarCatalogoBasico() {
        when(productoClient.obtenerProducto(10L))
                .thenReturn(new ProductoRemoto(10L, "Laptop Pro", new BigDecimal("1180.00"), true));
    }

    private void configurarReservaPagoYFacturaExitosos() {
        when(inventarioClient.reservar(any(ReservaRemotaRequest.class)))
                .thenAnswer(inv -> {
                    ReservaRemotaRequest req = inv.getArgument(0);
                    return new ReservaRemota(9100L + req.idPedido(), req.idPedido(), "RESERVADO");
                });
        when(pagoClient.registrarPago(any(PagoRemotoRequest.class), anyString()))
                .thenAnswer(inv -> {
                    PagoRemotoRequest req = inv.getArgument(0);
                    return new PagoRemoto(
                            500L + req.idPedido(),
                            req.idPedido(),
                            "APROBADO",
                            req.monto(),
                            "PAGO-" + req.idPedido(),
                            "0000");
                });
        when(facturacionSoapClient.emitirFactura(anyLong(), anyString(), any(BigDecimal.class), anyString()))
                .thenAnswer(inv -> new ResultadoFactura(
                        "F001-%08d".formatted((Long) inv.getArgument(0)),
                        "EMITIDA",
                        "2026-11-23"));
    }

    private static String pedidoSimpleJson(String numeroTarjeta) {
        return """
                {
                  "items": [{ "idProducto": 10, "cantidad": 1 }],
                  "metodoPago": "TARJETA",
                  "numeroTarjeta": "%s"
                }
                """.formatted(numeroTarjeta);
    }

    private static Long extraerId(String json) {
        return Long.valueOf(json.replaceAll("(?s).*?\"id\"\\s*:\\s*(\\d+).*", "$1"));
    }

    private String tokenCliente(Long idCliente) {
        return token("CLIENTE", idCliente);
    }

    private String token(String rol, Long idCliente) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 30, idCliente);
    }
}
