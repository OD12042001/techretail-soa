package com.techretail.techretail_inventario.inventario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.techretail.techretail_inventario.TokensDePrueba;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Contrato de inventario (S16–S20): alta, consulta, ajuste, reserva atomica,
 * confirmacion, liberacion, alertas y seguridad interna.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventarioControllerTests {

    private static final long TIENDA = 1L;
    private static final AtomicLong PRODUCTOS = new AtomicLong(10_000);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventarioService inventarioService;

    @MockitoBean
    private StockBajoPublisher stockBajoPublisher;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    @Value("${techretail.internal.service-key}")
    private String serviceKey;

    @Test
    void altaDevuelve201YConsultaLosTresSaldos() throws Exception {
        long producto = nuevoProducto();

        MvcResult alta = alta(producto, 10, 3);

        assertThat(alta.getResponse().getStatus()).isEqualTo(201);
        JsonNode cuerpo = leer(alta);
        assertThat(cuerpo.get("idProducto").asLong()).isEqualTo(producto);
        assertThat(cuerpo.get("idTienda").asLong()).isEqualTo(TIENDA);
        assertThat(cuerpo.get("stock").asInt()).isEqualTo(10);
        assertThat(cuerpo.get("stockReservado").asInt()).isZero();
        assertThat(cuerpo.get("stockDisponible").asInt()).isEqualTo(10);
        assertThat(cuerpo.get("stockMinimo").asInt()).isEqualTo(3);

        MvcResult consulta = consultar(producto);
        assertThat(consulta.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(consulta).get("stockDisponible").asInt()).isEqualTo(10);
    }

    @Test
    void unAltaDuplicadaDevuelve409() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 3);

        MvcResult duplicada = alta(producto, 5, 1);

        assertThat(duplicada.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(duplicada).get("message").asText()).contains("Ya existe");
    }

    @Test
    void consultarUnParInexistenteDevuelve404() throws Exception {
        MvcResult respuesta = consultar(nuevoProducto());

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(404);
        assertThat(leer(respuesta).get("message").asText()).contains("No existe inventario");
    }

    @Test
    void elAjusteActualizaStockYMinimo() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 3);

        MvcResult respuesta = ajustar(producto, 8, 2);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = leer(respuesta);
        assertThat(cuerpo.get("stock").asInt()).isEqualTo(8);
        assertThat(cuerpo.get("stockMinimo").asInt()).isEqualTo(2);
        assertThat(leer(consultar(producto)).get("stock").asInt()).isEqualTo(8);
    }

    @Test
    void elAjusteNoPuedeQuedarPorDebajoDeLoReservado() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 5, 0);
        assertThat(reservar(100, item(producto, 4)).getResponse().getStatus()).isEqualTo(201);

        MvcResult respuesta = ajustar(producto, 3, 0);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(respuesta).get("message").asText()).contains("STOCK_INSUFICIENTE");
        JsonNode estado = leer(consultar(producto));
        assertThat(estado.get("stock").asInt()).as("el ajuste rechazado no cambia el stock").isEqualTo(5);
        assertThat(estado.get("stockReservado").asInt()).isEqualTo(4);
    }

    @Test
    void laReservaIncrementaSoloElStockReservado() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);

        MvcResult respuesta = reservar(200, item(producto, 4));

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(201);
        JsonNode cuerpo = leer(respuesta);
        assertThat(cuerpo.get("idReserva").asLong()).isPositive();
        assertThat(cuerpo.get("idPedido").asLong()).isEqualTo(200);
        assertThat(cuerpo.get("estado").asText()).isEqualTo("RESERVADO");
        assertThat(cuerpo.get("fechaReserva").asText()).isNotBlank();
        assertThat(cuerpo.get("items").size()).isEqualTo(1);
        assertThat(cuerpo.get("items").get(0).get("cantidad").asInt()).isEqualTo(4);

        JsonNode estado = leer(consultar(producto));
        assertThat(estado.get("stock").asInt()).isEqualTo(10);
        assertThat(estado.get("stockReservado").asInt()).isEqualTo(4);
        assertThat(estado.get("stockDisponible").asInt()).isEqualTo(6);
    }

    @Test
    void laReservaSinStockDevuelve409YRevierteTodo() throws Exception {
        long productoA = nuevoProducto();
        long productoB = nuevoProducto();
        alta(productoA, 5, 0);
        alta(productoB, 1, 0);

        MvcResult respuesta = reservar(201, item(productoA, 3) + "," + item(productoB, 2));

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        String mensaje = leer(respuesta).get("message").asText();
        assertThat(mensaje).contains("STOCK_INSUFICIENTE");
        assertThat(mensaje).contains(String.valueOf(productoB));
        assertThat(leer(consultar(productoA)).get("stockReservado").asInt())
                .as("la transaccion completa se revierte")
                .isZero();
        assertThat(leer(consultar(productoB)).get("stockReservado").asInt()).isZero();
    }

    @Test
    void confirmarDescuentaStockYEsIdempotente() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);
        long idReserva = idReservaDe(reservar(202, item(producto, 4)));

        MvcResult primera = confirmar(idReserva);
        assertThat(primera.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(primera).get("estado").asText()).isEqualTo("CONFIRMADO");

        JsonNode trasConfirmar = leer(consultar(producto));
        assertThat(trasConfirmar.get("stock").asInt()).isEqualTo(6);
        assertThat(trasConfirmar.get("stockReservado").asInt()).isZero();

        MvcResult segunda = confirmar(idReserva);
        assertThat(segunda.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(segunda).get("estado").asText()).isEqualTo("CONFIRMADO");
        JsonNode trasRepetir = leer(consultar(producto));
        assertThat(trasRepetir.get("stock").asInt()).as("confirmar dos veces no descuenta dos veces").isEqualTo(6);
        assertThat(trasRepetir.get("stockReservado").asInt()).isZero();
    }

    @Test
    void liberarDevuelveLoReservadoYEsIdempotente() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);
        long idReserva = idReservaDe(reservar(203, item(producto, 4)));

        MvcResult primera = liberar(idReserva);
        assertThat(primera.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(primera).get("estado").asText()).isEqualTo("LIBERADO");

        JsonNode trasLiberar = leer(consultar(producto));
        assertThat(trasLiberar.get("stock").asInt()).isEqualTo(10);
        assertThat(trasLiberar.get("stockReservado").asInt()).isZero();

        MvcResult segunda = liberar(idReserva);
        assertThat(segunda.getResponse().getStatus()).isEqualTo(200);
        assertThat(leer(consultar(producto)).get("stockReservado").asInt()).isZero();
    }

    @Test
    void confirmarUnaReservaLiberadaDevuelve409() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);
        long idReserva = idReservaDe(reservar(204, item(producto, 2)));
        liberar(idReserva);

        MvcResult respuesta = confirmar(idReserva);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(respuesta).get("message").asText()).contains("liberada");
    }

    @Test
    void liberarUnaReservaConfirmadaDevuelve409() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);
        long idReserva = idReservaDe(reservar(205, item(producto, 2)));
        confirmar(idReserva);

        MvcResult respuesta = liberar(idReserva);

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(409);
        assertThat(leer(respuesta).get("message").asText()).contains("confirmada");
    }

    @Test
    void unaReservaInexistenteDevuelve404EnConfirmarYLiberar() throws Exception {
        assertThat(confirmar(999_999L).getResponse().getStatus()).isEqualTo(404);
        assertThat(liberar(999_999L).getResponse().getStatus()).isEqualTo(404);
    }

    @Test
    void unaReservaSinItemsDevuelve400() throws Exception {
        MvcResult respuesta = mockMvc.perform(post("/internal/inventario/reservas")
                .header("X-Service-Key", serviceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idPedido\":1,\"items\":[]}"))
                .andReturn();

        assertThat(respuesta.getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void laAlertaSePersisteSinDuplicadosYSePublicaUnaSolaVez() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 5, 2);

        assertThat(reservar(206, item(producto, 3)).getResponse().getStatus()).isEqualTo(201);

        JsonNode alerta = buscarAlerta(producto);
        assertThat(alerta).isNotNull();
        assertThat(alerta.get("stockActual").asInt()).isEqualTo(2);
        assertThat(alerta.get("estado").asText()).isEqualTo("PENDIENTE");
        verify(stockBajoPublisher).publicar(
                new StockBajoPublisher.EventoStockBajo(producto, TIENDA, 2, 2));

        assertThat(reservar(207, item(producto, 1)).getResponse().getStatus()).isEqualTo(201);

        assertThat(contarAlertas(producto)).as("no se duplican pendientes").isEqualTo(1);
        verify(stockBajoPublisher, times(1)).publicar(
                new StockBajoPublisher.EventoStockBajo(producto, TIENDA, 2, 2));
    }

    @Test
    void elAjusteQueBajaElStockTambienGeneraAlerta() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 2);

        assertThat(ajustar(producto, 2, 2).getResponse().getStatus()).isEqualTo(200);

        assertThat(buscarAlerta(producto)).isNotNull();
        verify(stockBajoPublisher).publicar(
                new StockBajoPublisher.EventoStockBajo(producto, TIENDA, 2, 2));
    }

    @Test
    void lasAlertasExigenRolDeGestion() throws Exception {
        assertThat(mockMvc.perform(get("/api/inventario/alertas")
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE"))).andReturn().getResponse().getStatus())
                .isEqualTo(403);
        assertThat(mockMvc.perform(get("/api/inventario/alertas")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO"))).andReturn().getResponse().getStatus())
                .isEqualTo(200);
    }

    @Test
    void laRutaInternaExigeXServiceKey() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 10, 0);
        String cuerpo = "{\"idPedido\":208,\"items\":[" + item(producto, 1) + "]}";

        MvcResult sinClave = mockMvc.perform(post("/internal/inventario/reservas")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andReturn();
        MvcResult claveInvalida = mockMvc.perform(post("/internal/inventario/reservas")
                .header("X-Service-Key", "clave-equivocada")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andReturn();
        MvcResult soloJwt = mockMvc.perform(post("/internal/inventario/reservas")
                .header(HttpHeaders.AUTHORIZATION, token("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andReturn();

        assertThat(sinClave.getResponse().getStatus()).isEqualTo(401);
        assertThat(claveInvalida.getResponse().getStatus()).isEqualTo(401);
        assertThat(soloJwt.getResponse().getStatus()).isEqualTo(401);
        assertThat(leer(sinClave).get("message").asText()).contains("X-Service-Key");
    }

    @Test
    void sinTokenLosEndpointsPublicosDevuelven401() throws Exception {
        assertThat(mockMvc.perform(get("/api/inventario/1/1")).andReturn().getResponse().getStatus())
                .isEqualTo(401);
        assertThat(mockMvc.perform(post("/api/inventario")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idProducto\":1,\"idTienda\":1,\"stock\":1,\"stockMinimo\":0}"))
                .andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mockMvc.perform(get("/api/inventario/alertas")).andReturn().getResponse().getStatus())
                .isEqualTo(401);
    }

    @Test
    void unClienteNoPuedeOperarElInventario() throws Exception {
        long producto = nuevoProducto();
        String autorizacion = token("CLIENTE");

        assertThat(mockMvc.perform(post("/api/inventario")
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idProducto\":" + producto + ",\"idTienda\":1,\"stock\":1,\"stockMinimo\":0}"))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(mockMvc.perform(get("/api/inventario/{p}/{t}", producto, TIENDA)
                .header(HttpHeaders.AUTHORIZATION, autorizacion))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(mockMvc.perform(put("/api/inventario/{p}/{t}", producto, TIENDA)
                .header(HttpHeaders.AUTHORIZATION, autorizacion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":1,\"stockMinimo\":0}"))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void dosReservasConcurrentesPorElUltimoStockSoloUnaGana() throws Exception {
        long producto = nuevoProducto();
        alta(producto, 5, 0);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch listo = new CountDownLatch(2);
        Callable<Boolean> intento = () -> {
            listo.countDown();
            listo.await(10, TimeUnit.SECONDS);
            try {
                inventarioService.reservar(new ReservaRequest(300L,
                        List.of(new ReservaItemRequest(producto, TIENDA, 5))));
                return true;
            } catch (StockInsuficienteException excepcion) {
                return false;
            }
        };

        try {
            Future<Boolean> primera = pool.submit(intento);
            Future<Boolean> segunda = pool.submit(intento);
            boolean ganoPrimera = primera.get(20, TimeUnit.SECONDS);
            boolean ganoSegunda = segunda.get(20, TimeUnit.SECONDS);

            assertThat(List.of(ganoPrimera, ganoSegunda)).as("exactamente una reserva gana").containsExactlyInAnyOrder(true, false);
        } finally {
            pool.shutdownNow();
        }

        JsonNode estado = leer(consultar(producto));
        assertThat(estado.get("stockReservado").asInt()).isEqualTo(5);
        assertThat(estado.get("stockDisponible").asInt()).isZero();
    }

    private long nuevoProducto() {
        return PRODUCTOS.incrementAndGet();
    }

    private MvcResult alta(long producto, int stock, int minimo) throws Exception {
        return mockMvc.perform(post("/api/inventario")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"idProducto":%d,"idTienda":%d,"stock":%d,"stockMinimo":%d}
                        """.formatted(producto, TIENDA, stock, minimo)))
                .andReturn();
    }

    private MvcResult consultar(long producto) throws Exception {
        return mockMvc.perform(get("/api/inventario/{p}/{t}", producto, TIENDA)
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO")))
                .andReturn();
    }

    private MvcResult ajustar(long producto, int stock, int minimo) throws Exception {
        return mockMvc.perform(put("/api/inventario/{p}/{t}", producto, TIENDA)
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stock\":%d,\"stockMinimo\":%d}".formatted(stock, minimo)))
                .andReturn();
    }

    private MvcResult reservar(long idPedido, String items) throws Exception {
        return mockMvc.perform(post("/internal/inventario/reservas")
                .header("X-Service-Key", serviceKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idPedido\":%d,\"items\":[%s]}".formatted(idPedido, items)))
                .andReturn();
    }

    private MvcResult confirmar(long idReserva) throws Exception {
        return mockMvc.perform(post("/internal/inventario/reservas/{id}/confirmar", idReserva)
                .header("X-Service-Key", serviceKey))
                .andReturn();
    }

    private MvcResult liberar(long idReserva) throws Exception {
        return mockMvc.perform(post("/internal/inventario/reservas/{id}/liberar", idReserva)
                .header("X-Service-Key", serviceKey))
                .andReturn();
    }

    private String item(long producto, int cantidad) {
        return "{\"idProducto\":%d,\"idTienda\":%d,\"cantidad\":%d}".formatted(producto, TIENDA, cantidad);
    }

    private long idReservaDe(MvcResult resultado) throws Exception {
        return leer(resultado).get("idReserva").asLong();
    }

    private JsonNode alertas() throws Exception {
        return leer(mockMvc.perform(get("/api/inventario/alertas")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO"))).andReturn());
    }

    private JsonNode buscarAlerta(long producto) throws Exception {
        for (JsonNode alerta : alertas()) {
            if (alerta.get("idProducto").asLong() == producto && alerta.get("idTienda").asLong() == TIENDA) {
                return alerta;
            }
        }
        return null;
    }

    private long contarAlertas(long producto) throws Exception {
        long total = 0;
        for (JsonNode alerta : alertas()) {
            if (alerta.get("idProducto").asLong() == producto && alerta.get("idTienda").asLong() == TIENDA) {
                total++;
            }
        }
        return total;
    }

    private String token(String rol) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 30);
    }

    private JsonNode leer(MvcResult resultado) throws Exception {
        return objectMapper.readTree(resultado.getResponse().getContentAsString());
    }
}
