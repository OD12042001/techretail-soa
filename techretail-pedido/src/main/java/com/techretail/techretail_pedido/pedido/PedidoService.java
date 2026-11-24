package com.techretail.techretail_pedido.pedido;

import com.techretail.techretail_pedido.integracion.ClienteFeignClient;
import com.techretail.techretail_pedido.integracion.ClienteFeignClient.ClienteRemoto;
import com.techretail.techretail_pedido.integracion.FacturacionException;
import com.techretail.techretail_pedido.integracion.FacturacionSoapClient;
import com.techretail.techretail_pedido.integracion.FacturacionSoapClient.ResultadoFactura;
import com.techretail.techretail_pedido.integracion.IntegracionException;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient.ItemReservaRemota;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient.ReservaRemota;
import com.techretail.techretail_pedido.integracion.InventarioFeignClient.ReservaRemotaRequest;
import com.techretail.techretail_pedido.integracion.PagoFeignClient;
import com.techretail.techretail_pedido.integracion.PagoFeignClient.PagoRemoto;
import com.techretail.techretail_pedido.integracion.PagoFeignClient.PagoRemotoRequest;
import com.techretail.techretail_pedido.integracion.ProductoFeignClient;
import com.techretail.techretail_pedido.integracion.ProductoFeignClient.ProductoRemoto;
import com.techretail.techretail_pedido.pedido.PedidoConfirmadoPublisher.EventoPedidoConfirmado;
import com.techretail.techretail_pedido.pedido.PedidoPersistenciaService.LineaCalculada;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Orquestador de la saga sincrona de compra y ciclo de vida del pedido
 * (D2, D3, D4, D5, D6, D9, D11, P5).
 */
@Service
public class PedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

    public static final long TIENDA_POR_DEFECTO = 1L;
    private static final BigDecimal FACTOR_IGV = new BigDecimal("1.18");
    private static final String METODO_TARJETA = "TARJETA";
    private static final String VENCIMIENTO_POR_DEFECTO = "12/29";
    private static final String CVV_POR_DEFECTO = "123";

    private final PedidoPersistenciaService persistencia;
    private final ClienteFeignClient clienteClient;
    private final ProductoFeignClient productoClient;
    private final InventarioFeignClient inventarioClient;
    private final PagoFeignClient pagoClient;
    private final FacturacionSoapClient facturacionSoapClient;
    private final PedidoConfirmadoPublisher pedidoConfirmadoPublisher;
    private final String rucGenerico;

    public PedidoService(
            PedidoPersistenciaService persistencia,
            ClienteFeignClient clienteClient,
            ProductoFeignClient productoClient,
            InventarioFeignClient inventarioClient,
            PagoFeignClient pagoClient,
            FacturacionSoapClient facturacionSoapClient,
            PedidoConfirmadoPublisher pedidoConfirmadoPublisher,
            @Value("${techretail.pedido.ruc-generico:20000000000}") String rucGenerico) {
        this.persistencia = persistencia;
        this.clienteClient = clienteClient;
        this.productoClient = productoClient;
        this.inventarioClient = inventarioClient;
        this.pagoClient = pagoClient;
        this.facturacionSoapClient = facturacionSoapClient;
        this.pedidoConfirmadoPublisher = pedidoConfirmadoPublisher;
        this.rucGenerico = rucGenerico;
    }

    public ResultadoCreacion crearPedido(
            CrearPedidoRequest peticion,
            String claveIdempotencia,
            Long idClienteToken,
            boolean privilegiado) {

        Long idCliente = resolverIdCliente(peticion, idClienteToken, privilegiado);
        DatosTarjetaValidados tarjeta = validarDatosPagoYRuc(peticion);
        String claveLimpia = normalizarOpcional(claveIdempotencia);

        if (claveLimpia != null) {
            Optional<PedidoResponse> existente =
                    persistencia.buscarPorClaveIdempotencia(claveLimpia, idCliente);
            if (existente.isPresent()) {
                return new ResultadoCreacion(existente.get(), true);
            }
        }

        // 1. Validar cliente existente y ACTIVO en techretail-cliente
        ClienteRemoto cliente = consultarClienteActivo(idCliente);

        // 2. Validar productos disponibles y calcular totales con IGV incluido (D4)
        List<LineaCalculada> lineas = calcularLineas(peticion.items());
        BigDecimal total = lineas.stream()
                .map(LineaCalculada::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = total.divide(FACTOR_IGV, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(subtotal).setScale(2, RoundingMode.HALF_UP);

        // 3. Persistir pedido PENDIENTE y reservar stock atomico en techretail-inventario
        Long idTiendaPrincipal = lineas.getFirst().idTienda();
        Pedido pedido = persistencia.crearPendiente(
                idCliente,
                idTiendaPrincipal,
                subtotal,
                igv,
                total,
                tarjeta.metodoPago(),
                claveLimpia,
                lineas);
        Long idPedido = pedido.getId();

        Long idReserva = reservarStockConCompensacion(idPedido, lineas);
        persistencia.registrarReserva(idPedido, idReserva);

        // 4. Procesar cobro en techretail-pago; si rechaza o falla, liberar reserva
        String titularEfectivo = tarjeta.titular() != null
                ? tarjeta.titular()
                : normalizarTitularCliente(cliente.nombres());
        String clavePago = claveLimpia != null ? claveLimpia : "PEDIDO-" + idPedido;

        PagoRemoto pago;
        try {
            pago = pagoClient.registrarPago(
                    new PagoRemotoRequest(
                            idPedido,
                            idCliente,
                            total,
                            tarjeta.metodoPago(),
                            tarjeta.numeroTarjeta(),
                            titularEfectivo,
                            tarjeta.vencimiento(),
                            tarjeta.cvv()),
                    clavePago);
        } catch (RuntimeException ex) {
            liberarReservaSegura(idReserva, idPedido);
            PedidoResponse rechazado = persistencia.marcarPagoRechazado(
                    idPedido,
                    null,
                    null,
                     null,
                    "Fallo al procesar cobro: " + ex.getMessage());
            return new ResultadoCreacion(rechazado, false);
        }

        if (pago == null || !"APROBADO".equalsIgnoreCase(pago.estado())) {
            liberarReservaSegura(idReserva, idPedido);
            PedidoResponse rechazado = persistencia.marcarPagoRechazado(
                    idPedido,
                    pago != null ? pago.id() : null,
                    pago != null ? pago.referencia() : null,
                    pago != null ? pago.ultimos4() : null,
                    "Pago rechazado por el procesador");
            return new ResultadoCreacion(rechazado, false);
        }

        // 5. Confirmar reserva de stock tras cobro aprobado
        try {
            inventarioClient.confirmar(idReserva);
            persistencia.registrarPagoYConfirmacion(
                    idPedido,
                    pago.id(),
                    pago.referencia(),
                    pago.ultimos4());
        } catch (RuntimeException ex) {
            log.warn("Pago {} aprobado pero fallo confirmacion de reserva {} en pedido {}: {}",
                    pago.id(), idReserva, idPedido, ex.getMessage());
            String rucPendiente = resolverRuc(peticion.ruc(), cliente);
            PedidoResponse pendiente = persistencia.marcarFacturacionPendiente(
                    idPedido,
                    rucPendiente,
                    null,
                    "Reconciliacion requerida al confirmar stock: " + ex.getMessage());
            return new ResultadoCreacion(pendiente, false);
        }

        // 6. Emitir comprobante SOAP; si falla o SUNAT rechaza, conservar pago y stock
        String rucEfectivo = resolverRuc(peticion.ruc(), cliente);
        ResultadoFactura factura;
        try {
            factura = facturacionSoapClient.emitirFactura(
                    idPedido,
                    rucEfectivo,
                    total,
                    "Pedido " + idPedido);
        } catch (FacturacionException ex) {
            log.warn("Facturacion SOAP fallo para el pedido {}: {}", idPedido, ex.getMessage());
            PedidoResponse pendiente = persistencia.marcarFacturacionPendiente(
                    idPedido,
                    rucEfectivo,
                    null,
                    "Facturacion pendiente: " + ex.getMessage());
            return new ResultadoCreacion(pendiente, false);
        } catch (RuntimeException ex) {
            log.warn("Error inesperado invocando Facturacion SOAP para el pedido {}: {}",
                    idPedido, ex.getMessage());
            PedidoResponse pendiente = persistencia.marcarFacturacionPendiente(
                    idPedido,
                    rucEfectivo,
                    null,
                    "Facturacion pendiente por error de comunicacion");
            return new ResultadoCreacion(pendiente, false);
        }

        if (factura == null || !"EMITIDA".equalsIgnoreCase(factura.estado())) {
            String estadoFactura = factura != null ? factura.estado() : "SIN_RESPUESTA";
            String numero = factura != null ? factura.numeroFactura() : null;
            PedidoResponse pendiente = persistencia.marcarFacturacionPendiente(
                    idPedido,
                    rucEfectivo,
                    numero,
                    "Comprobante no emitido por SUNAT (" + estadoFactura + ")");
            return new ResultadoCreacion(pendiente, false);
        }

        // 7. Camino feliz: marcar FACTURADO y publicar pedido.confirmado
        PedidoResponse facturado = persistencia.marcarFacturado(
                idPedido,
                rucEfectivo,
                factura.numeroFactura());
        publicarPedidoConfirmadoSeguro(idPedido, idCliente, total, facturado.estado());
        return new ResultadoCreacion(facturado, false);
    }

    public PedidoResponse consultar(Long id, Long idClienteToken, boolean privilegiado) {
        return persistencia.consultar(id, idClienteToken, privilegiado);
    }

    public List<PedidoResponse> listar(Long idClienteToken, boolean privilegiado) {
        return persistencia.listar(idClienteToken, privilegiado);
    }

    public PedidoResponse registrarDevolucion(
            Long id,
            DevolucionRequest peticion,
            Long idClienteToken,
            boolean privilegiado) {
        String motivo = peticion != null ? peticion.motivo() : null;
        validarSinCaracterNulo(motivo, "motivo");
        return persistencia.registrarDevolucion(id, motivo, idClienteToken, privilegiado);
    }

    public PedidoResponse cambiarEstado(Long id, CambioEstadoPedidoRequest peticion) {
        validarSinCaracterNulo(peticion.estado(), "estado");
        validarSinCaracterNulo(peticion.motivo(), "motivo");
        validarSinCaracterNulo(peticion.numeroFactura(), "numeroFactura");
        return persistencia.cambiarEstadoAdministrativo(id, peticion);
    }

    private ClienteRemoto consultarClienteActivo(Long idCliente) {
        ClienteRemoto cliente;
        try {
            cliente = clienteClient.obtenerCliente(idCliente);
        } catch (IntegracionException ex) {
            if (ex.getCodigoHttp() == 404) {
                throw new PedidoNegocioException(
                        HttpStatus.NOT_FOUND,
                        "Cliente no encontrado: " + idCliente);
            }
            throw ex;
        }
        if (cliente == null) {
            throw new PedidoNegocioException(HttpStatus.NOT_FOUND, "Cliente no encontrado: " + idCliente);
        }
        if (!"ACTIVO".equalsIgnoreCase(cliente.estado())) {
            throw new PedidoNegocioException(
                    HttpStatus.CONFLICT,
                    "El cliente " + idCliente + " no se encuentra ACTIVO");
        }
        return cliente;
    }

    private List<LineaCalculada> calcularLineas(List<CrearPedidoRequest.ItemPedidoRequest> items) {
        List<LineaCalculada> resultado = new ArrayList<>(items.size());
        for (CrearPedidoRequest.ItemPedidoRequest item : items) {
            ProductoRemoto producto;
            try {
                producto = productoClient.obtenerProducto(item.idProducto());
            } catch (IntegracionException ex) {
                if (ex.getCodigoHttp() == 404) {
                    throw new PedidoNegocioException(
                            HttpStatus.NOT_FOUND,
                            "Producto no encontrado: " + item.idProducto());
                }
                throw ex;
            }
            if (producto == null) {
                throw new PedidoNegocioException(
                        HttpStatus.NOT_FOUND,
                        "Producto no encontrado: " + item.idProducto());
            }
            if (!producto.disponible()) {
                throw new PedidoNegocioException(
                        HttpStatus.CONFLICT,
                        "PRODUCTO_NO_DISPONIBLE: el producto " + item.idProducto() + " no esta disponible");
            }
            if (producto.precio() == null || producto.precio().signum() <= 0) {
                throw new PedidoNegocioException(
                        HttpStatus.CONFLICT,
                        "El producto " + item.idProducto() + " no tiene un precio valido");
            }

            long idTienda = item.idTienda() != null ? item.idTienda() : TIENDA_POR_DEFECTO;
            BigDecimal precioUnitario = producto.precio().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotalLinea = precioUnitario
                    .multiply(BigDecimal.valueOf(item.cantidad()))
                    .setScale(2, RoundingMode.HALF_UP);

            resultado.add(new LineaCalculada(
                    producto.id() != null ? producto.id() : item.idProducto(),
                    idTienda,
                    producto.nombre(),
                    item.cantidad(),
                    precioUnitario,
                    subtotalLinea));
        }
        return resultado;
    }

    private Long reservarStockConCompensacion(Long idPedido, List<LineaCalculada> lineas) {
        Map<ClaveProductoTienda, Integer> acumulados = new LinkedHashMap<>();
        for (LineaCalculada linea : lineas) {
            acumulados.merge(
                    new ClaveProductoTienda(linea.idProducto(), linea.idTienda()),
                    linea.cantidad(),
                    Integer::sum);
        }
        List<ItemReservaRemota> itemsReserva = acumulados.entrySet().stream()
                .map(e -> new ItemReservaRemota(e.getKey().idProducto(), e.getKey().idTienda(), e.getValue()))
                .toList();

        ReservaRemota reserva;
        try {
            reserva = inventarioClient.reservar(new ReservaRemotaRequest(idPedido, itemsReserva));
        } catch (IntegracionException ex) {
            persistencia.marcarCanceladoPorStock(idPedido, ex.getMessage());
            if (ex.getCodigoHttp() == 409) {
                String detalle = ex.getMessage() != null && ex.getMessage().contains("STOCK_INSUFICIENTE")
                        ? ex.getMessage()
                        : "STOCK_INSUFICIENTE: stock no disponible para el pedido " + idPedido;
                throw new PedidoNegocioException(HttpStatus.CONFLICT, detalle);
            }
            throw ex;
        } catch (RuntimeException ex) {
            persistencia.marcarCanceladoPorStock(idPedido, ex.getMessage());
            throw new IntegracionException("inventarioClient", 503, "Inventario no disponible", ex);
        }

        if (reserva == null || reserva.idReserva() == null) {
            persistencia.marcarCanceladoPorStock(idPedido, "Inventario no devolvio idReserva");
            throw new IntegracionException("inventarioClient", 502, "Respuesta de reserva incompleta");
        }
        return reserva.idReserva();
    }

    private void liberarReservaSegura(Long idReserva, Long idPedido) {
        if (idReserva == null) {
            return;
        }
        try {
            inventarioClient.liberar(idReserva);
        } catch (RuntimeException ex) {
            log.warn("No se pudo liberar la reserva {} del pedido {} durante compensacion: {}",
                    idReserva, idPedido, ex.getMessage());
        }
    }

    private void publicarPedidoConfirmadoSeguro(Long idPedido, Long idCliente, BigDecimal total, String estado) {
        try {
            pedidoConfirmadoPublisher.publicar(
                    new EventoPedidoConfirmado(idPedido, idCliente, total, estado));
        } catch (AmqpException ex) {
            log.warn("El pedido {} quedo FACTURADO pero fallo la publicacion AMQP de pedido.confirmado: {}",
                    idPedido, ex.getMessage());
        }
    }

    private static Long resolverIdCliente(
            CrearPedidoRequest peticion,
            Long idClienteToken,
            boolean privilegiado) {
        if (privilegiado) {
            if (peticion.idCliente() == null) {
                throw new PedidoNegocioException(
                        HttpStatus.BAD_REQUEST,
                        "idCliente es obligatorio cuando el pedido lo registra ADMIN o EMPLEADO");
            }
            return peticion.idCliente();
        }
        if (idClienteToken == null) {
            throw new PedidoNegocioException(
                    HttpStatus.FORBIDDEN,
                    "El token CLIENTE no identifica un idCliente de negocio");
        }
        if (peticion.idCliente() != null && !peticion.idCliente().equals(idClienteToken)) {
            throw new PedidoNegocioException(
                    HttpStatus.FORBIDDEN,
                    "Un CLIENTE no puede registrar pedidos a nombre de otro cliente");
        }
        return idClienteToken;
    }

    private static DatosTarjetaValidados validarDatosPagoYRuc(CrearPedidoRequest peticion) {
        validarSinCaracterNulo(peticion.metodoPago(), "metodoPago");
        validarSinCaracterNulo(peticion.ruc(), "ruc");

        String metodo = normalizarOpcional(peticion.metodoPago());
        String metodoEfectivo = metodo == null ? METODO_TARJETA : metodo.toUpperCase();
        if (!METODO_TARJETA.equals(metodoEfectivo)) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "metodoPago debe ser TARJETA");
        }

        String numeroTarjeta = peticion.numeroTarjetaEfectivo();
        validarSinCaracterNulo(numeroTarjeta, "numeroTarjeta");
        if (numeroTarjeta == null || !numeroTarjeta.matches("\\d{13,19}")) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "numeroTarjeta es obligatorio y debe tener entre 13 y 19 digitos");
        }

        String marca = peticion.marcaEfectiva();
        validarSinCaracterNulo(marca, "marca");
        if (marca != null && marca.length() > 30) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "marca no puede superar 30 caracteres");
        }

        String titular = peticion.titularEfectivo();
        validarSinCaracterNulo(titular, "titular");
        if (titular != null && titular.length() > 100) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "titular no puede superar 100 caracteres");
        }

        String vencimiento = peticion.vencimientoEfectivo();
        validarSinCaracterNulo(vencimiento, "vencimiento");
        String vencimientoEfectivo = vencimiento == null ? VENCIMIENTO_POR_DEFECTO : vencimiento;
        if (!vencimientoEfectivo.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "vencimiento debe tener el formato MM/AA");
        }

        String cvv = peticion.cvvEfectivo();
        validarSinCaracterNulo(cvv, "cvv");
        String cvvEfectivo = cvv == null ? CVV_POR_DEFECTO : cvv;
        if (!cvvEfectivo.matches("\\d{3,4}")) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "cvv debe tener 3 o 4 digitos");
        }

        String ruc = normalizarOpcional(peticion.ruc());
        if (ruc != null && !ruc.matches("\\d{11}")) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "ruc debe tener exactamente 11 digitos");
        }

        return new DatosTarjetaValidados(
                metodoEfectivo,
                numeroTarjeta,
                titular,
                vencimientoEfectivo,
                cvvEfectivo);
    }

    private String resolverRuc(String rucExplicito, ClienteRemoto cliente) {
        String rucLimpio = normalizarOpcional(rucExplicito);
        if (rucLimpio != null) {
            return rucLimpio;
        }
        if ("RUC".equalsIgnoreCase(cliente.tipoDocumento())
                && cliente.numeroDocumento() != null
                && cliente.numeroDocumento().trim().matches("\\d{11}")) {
            return cliente.numeroDocumento().trim();
        }
        return rucGenerico;
    }

    private static String normalizarTitularCliente(String nombres) {
        if (nombres == null || nombres.isBlank()) {
            return "CLIENTE TECHRETAIL";
        }
        String limpio = nombres.trim();
        return limpio.length() <= 100 ? limpio : limpio.substring(0, 100);
    }

    private static String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private static void validarSinCaracterNulo(String valor, String campo) {
        if (valor != null && valor.indexOf('\0') >= 0) {
            throw new PedidoNegocioException(
                    HttpStatus.BAD_REQUEST,
                    campo + " contiene caracteres nulos no permitidos");
        }
    }

    public record ResultadoCreacion(PedidoResponse pedido, boolean existente) {
    }

    private record DatosTarjetaValidados(
            String metodoPago,
            String numeroTarjeta,
            String titular,
            String vencimiento,
            String cvv) {
    }

    private record ClaveProductoTienda(Long idProducto, Long idTienda) {
    }
}
