package com.techretail.techretail_pedido.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Operaciones transaccionales cortas sobre {@code db_pedido}.
 *
 * <p>Separar cada hito de persistencia evita mantener una conexion JDBC abierta
 * mientras se invocan servicios HTTP/SOAP externos y garantiza que los estados
 * compensados ({@code CANCELADO}, {@code PAGO_RECHAZADO},
 * {@code FACTURACION_PENDIENTE}) queden grabados incluso cuando la saga falla
 * parcialmente.</p>
 */
@Service
public class PedidoPersistenciaService {

    private final PedidoRepository repository;

    public PedidoPersistenciaService(PedidoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Optional<PedidoResponse> buscarPorClaveIdempotencia(String clave, Long idClienteEsperado) {
        return repository.findByClaveIdempotencia(clave).map(existente -> {
            if (!existente.getIdCliente().equals(idClienteEsperado)) {
                throw new PedidoNegocioException(
                        HttpStatus.CONFLICT,
                        "Idempotency-Key ya utilizada para otro cliente");
            }
            return PedidoResponse.desde(existente);
        });
    }

    @Transactional
    public Pedido crearPendiente(
            Long idCliente,
            Long idTiendaPrincipal,
            BigDecimal subtotal,
            BigDecimal igv,
            BigDecimal total,
            String metodoPago,
            String claveIdempotencia,
            List<LineaCalculada> lineas) {

        LocalDateTime ahora = ahoraTruncado();
        Pedido pedido = new Pedido(
                idCliente,
                idTiendaPrincipal,
                EstadoPedido.PENDIENTE.name(),
                subtotal,
                igv,
                total,
                metodoPago,
                claveIdempotencia,
                ahora);

        for (LineaCalculada linea : lineas) {
            pedido.agregarItem(new PedidoItem(
                    linea.idProducto(),
                    linea.idTienda(),
                    linea.nombreProducto(),
                    linea.cantidad(),
                    linea.precioUnitario(),
                    linea.subtotal()));
        }
        return repository.saveAndFlush(pedido);
    }

    @Transactional
    public void registrarReserva(Long idPedido, Long idReserva) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setIdReserva(idReserva);
        pedido.setFechaActualizacion(ahoraTruncado());
    }

    @Transactional
    public void marcarCanceladoPorStock(Long idPedido, String motivo) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setEstado(EstadoPedido.CANCELADO.name());
        pedido.setMotivoEstado(recortar(motivo));
        pedido.setFechaActualizacion(ahoraTruncado());
    }

    @Transactional
    public PedidoResponse marcarPagoRechazado(
            Long idPedido,
            Long idPago,
            String referenciaPago,
            String ultimos4,
            String motivo) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setEstado(EstadoPedido.PAGO_RECHAZADO.name());
        pedido.setIdPago(idPago);
        pedido.setReferenciaPago(referenciaPago);
        pedido.setUltimos4Tarjeta(ultimos4);
        pedido.setMotivoEstado(recortar(motivo));
        pedido.setFechaActualizacion(ahoraTruncado());
        return PedidoResponse.desde(pedido);
    }

    @Transactional
    public void registrarPagoYConfirmacion(
            Long idPedido,
            Long idPago,
            String referenciaPago,
            String ultimos4) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setEstado(EstadoPedido.CONFIRMADO.name());
        pedido.setIdPago(idPago);
        pedido.setReferenciaPago(referenciaPago);
        pedido.setUltimos4Tarjeta(ultimos4);
        pedido.setFechaActualizacion(ahoraTruncado());
    }

    @Transactional
    public PedidoResponse marcarFacturado(Long idPedido, String ruc, String numeroFactura) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setEstado(EstadoPedido.FACTURADO.name());
        pedido.setRucFacturacion(ruc);
        pedido.setNumeroFactura(numeroFactura);
        pedido.setMotivoEstado(null);
        pedido.setFechaActualizacion(ahoraTruncado());
        return PedidoResponse.desde(pedido);
    }

    @Transactional
    public PedidoResponse marcarFacturacionPendiente(
            Long idPedido,
            String ruc,
            String numeroFactura,
            String motivo) {
        Pedido pedido = obtenerEntidad(idPedido);
        pedido.setEstado(EstadoPedido.FACTURACION_PENDIENTE.name());
        pedido.setRucFacturacion(ruc);
        pedido.setNumeroFactura(numeroFactura);
        pedido.setMotivoEstado(recortar(motivo));
        pedido.setFechaActualizacion(ahoraTruncado());
        return PedidoResponse.desde(pedido);
    }

    @Transactional(readOnly = true)
    public PedidoResponse consultar(Long id, Long idClienteToken, boolean privilegiado) {
        Pedido pedido = obtenerEntidad(id);
        verificarPropiedad(pedido, idClienteToken, privilegiado);
        return PedidoResponse.desde(pedido);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponse> listar(Long idClienteToken, boolean privilegiado) {
        if (privilegiado) {
            return repository.findAllByOrderByFechaCreacionDescIdDesc().stream()
                    .map(PedidoResponse::desde)
                    .toList();
        }
        if (idClienteToken == null) {
            throw new PedidoNegocioException(
                    HttpStatus.FORBIDDEN,
                    "El token CLIENTE no incluye el claim idCliente");
        }
        return repository.findByIdClienteOrderByFechaCreacionDescIdDesc(idClienteToken).stream()
                .map(PedidoResponse::desde)
                .toList();
    }

    @Transactional
    public PedidoResponse registrarDevolucion(
            Long id,
            String motivo,
            Long idClienteToken,
            boolean privilegiado) {
        Pedido pedido = obtenerEntidad(id);
        verificarPropiedad(pedido, idClienteToken, privilegiado);

        if (EstadoPedido.DEVUELTO.name().equals(pedido.getEstado())) {
            return PedidoResponse.desde(pedido);
        }
        if (!EstadoPedido.FACTURADO.name().equals(pedido.getEstado())) {
            throw new PedidoNegocioException(
                    HttpStatus.CONFLICT,
                    "Solo se admite devolucion desde el estado FACTURADO (actual: " + pedido.getEstado() + ")");
        }

        pedido.setEstado(EstadoPedido.DEVUELTO.name());
        String motivoEfectivo = (motivo == null || motivo.isBlank())
                ? "Devolucion solicitada"
                : motivo.trim();
        pedido.setMotivoEstado(recortar(motivoEfectivo));
        pedido.setFechaActualizacion(ahoraTruncado());
        return PedidoResponse.desde(pedido);
    }

    @Transactional
    public PedidoResponse cambiarEstadoAdministrativo(Long id, CambioEstadoPedidoRequest peticion) {
        EstadoPedido nuevoEstado = EstadoPedido.desde(peticion.estado())
                .orElseThrow(() -> new PedidoNegocioException(
                        HttpStatus.BAD_REQUEST,
                        "Estado de pedido fuera del catalogo: " + peticion.estado()));

        Pedido pedido = obtenerEntidad(id);
        pedido.setEstado(nuevoEstado.name());
        if (peticion.motivo() != null && !peticion.motivo().isBlank()) {
            pedido.setMotivoEstado(recortar(peticion.motivo().trim()));
        }
        if (peticion.numeroFactura() != null && !peticion.numeroFactura().isBlank()) {
            pedido.setNumeroFactura(peticion.numeroFactura().trim());
        }
        pedido.setFechaActualizacion(ahoraTruncado());
        return PedidoResponse.desde(pedido);
    }

    private Pedido obtenerEntidad(Long id) {
        return repository.findConItemsById(id)
                .orElseThrow(() -> new PedidoNegocioException(HttpStatus.NOT_FOUND, "Pedido no encontrado"));
    }

    private static void verificarPropiedad(Pedido pedido, Long idClienteToken, boolean privilegiado) {
        if (privilegiado) {
            return;
        }
        if (idClienteToken == null || !idClienteToken.equals(pedido.getIdCliente())) {
            throw new PedidoNegocioException(
                    HttpStatus.FORBIDDEN,
                    "No tiene permisos para acceder a este pedido");
        }
    }

    private static LocalDateTime ahoraTruncado() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= 255 ? texto : texto.substring(0, 255);
    }

    public record LineaCalculada(
            Long idProducto,
            Long idTienda,
            String nombreProducto,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal) {
    }
}
