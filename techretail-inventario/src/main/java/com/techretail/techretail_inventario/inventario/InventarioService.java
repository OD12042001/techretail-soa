package com.techretail.techretail_inventario.inventario;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de stock y reservas (S16–S19).
 *
 * <p>La reserva es atomica por sentencia: el update condicional
 * {@code stock_reservado = stock_reservado + cantidad} solo aplica si
 * {@code stock - stock_reservado >= cantidad}. Si un item falla, la excepcion
 * revierte la transaccion completa y no queda stock reservado a medias.</p>
 */
@Service
public class InventarioService {

    private final InventarioRepository inventarios;
    private final ReservaCabeceraRepository cabeceras;
    private final ReservaRepository reservas;
    private final AlertaRepository alertas;
    private final StockBajoPublisher stockBajoPublisher;

    public InventarioService(InventarioRepository inventarios, ReservaCabeceraRepository cabeceras,
            ReservaRepository reservas, AlertaRepository alertas, StockBajoPublisher stockBajoPublisher) {
        this.inventarios = inventarios;
        this.cabeceras = cabeceras;
        this.reservas = reservas;
        this.alertas = alertas;
        this.stockBajoPublisher = stockBajoPublisher;
    }

    @Transactional
    public InventarioResponse crear(InventarioRequest peticion) {
        if (inventarios.existsByIdProductoAndIdTienda(peticion.idProducto(), peticion.idTienda())) {
            throw new InventarioDuplicadoException(peticion.idProducto(), peticion.idTienda());
        }

        Inventario inventario = new Inventario();
        inventario.setIdProducto(peticion.idProducto());
        inventario.setIdTienda(peticion.idTienda());
        inventario.setStock(peticion.stock());
        inventario.setStockMinimo(peticion.stockMinimo());
        inventario.setStockReservado(0);

        return aResponse(inventarios.save(inventario));
    }

    @Transactional(readOnly = true)
    public InventarioResponse consultar(Long idProducto, Long idTienda) {
        return aResponse(buscar(idProducto, idTienda));
    }

    @Transactional
    public InventarioResponse ajustar(Long idProducto, Long idTienda, AjusteStockRequest peticion) {
        int filas = inventarios.ajustar(idProducto, idTienda, peticion.stock(), peticion.stockMinimo());
        if (filas == 0) {
            if (!inventarios.existsByIdProductoAndIdTienda(idProducto, idTienda)) {
                throw new InventarioNoEncontradoException(idProducto, idTienda);
            }
            throw new StockInsuficienteException(List.of(idProducto));
        }

        Inventario actualizado = buscar(idProducto, idTienda);
        evaluarAlerta(actualizado);
        return aResponse(actualizado);
    }

    @Transactional
    public ReservaResponse reservar(ReservaRequest peticion) {
        List<Long> sinStock = new ArrayList<>();
        for (ReservaItemRequest item : peticion.items()) {
            int filas = inventarios.reservar(item.idProducto(), item.idTienda(), item.cantidad());
            if (filas == 0) {
                sinStock.add(item.idProducto());
            }
        }
        if (!sinStock.isEmpty()) {
            throw new StockInsuficienteException(sinStock);
        }

        ReservaCabecera cabecera = new ReservaCabecera();
        cabecera.setIdPedido(peticion.idPedido());
        for (ReservaItemRequest item : peticion.items()) {
            Reserva reserva = new Reserva();
            reserva.setIdPedido(peticion.idPedido());
            reserva.setIdProducto(item.idProducto());
            reserva.setIdTienda(item.idTienda());
            reserva.setCantidad(item.cantidad());
            cabecera.agregarItem(reserva);
        }
        ReservaCabecera guardada = cabeceras.saveAndFlush(cabecera);

        for (ReservaItemRequest item : peticion.items()) {
            evaluarAlerta(item.idProducto(), item.idTienda());
        }
        return aResponse(guardada);
    }

    @Transactional
    public ReservaResponse confirmar(Long idReserva) {
        ReservaCabecera cabecera = buscarReserva(idReserva);
        if (ReservaCabecera.CONFIRMADO.equals(cabecera.getEstado())) {
            return aResponse(cabecera);
        }
        if (ReservaCabecera.LIBERADO.equals(cabecera.getEstado())) {
            throw new EstadoReservaInvalidoException(
                    "La reserva " + idReserva + " fue liberada y no se puede confirmar");
        }

        List<Reserva> items = reservas.findByCabeceraIdOrderByIdAsc(idReserva);
        for (Reserva item : items) {
            int filas = inventarios.confirmar(item.getIdProducto(), item.getIdTienda(), item.getCantidad());
            if (filas == 0) {
                throw new StockInsuficienteException(List.of(item.getIdProducto()));
            }
        }

        ReservaCabecera actualizada = buscarReserva(idReserva);
        actualizada.setEstado(ReservaCabecera.CONFIRMADO);
        cabeceras.save(actualizada);
        marcarItems(idReserva, ReservaCabecera.CONFIRMADO);

        for (Reserva item : items) {
            evaluarAlerta(item.getIdProducto(), item.getIdTienda());
        }
        return aResponse(actualizada);
    }

    @Transactional
    public ReservaResponse liberar(Long idReserva) {
        ReservaCabecera cabecera = buscarReserva(idReserva);
        if (ReservaCabecera.LIBERADO.equals(cabecera.getEstado())) {
            return aResponse(cabecera);
        }
        if (ReservaCabecera.CONFIRMADO.equals(cabecera.getEstado())) {
            throw new EstadoReservaInvalidoException(
                    "La reserva " + idReserva + " fue confirmada y no se puede liberar");
        }

        List<Reserva> items = reservas.findByCabeceraIdOrderByIdAsc(idReserva);
        for (Reserva item : items) {
            int filas = inventarios.liberar(item.getIdProducto(), item.getIdTienda(), item.getCantidad());
            if (filas == 0) {
                throw new StockInsuficienteException(List.of(item.getIdProducto()));
            }
        }

        ReservaCabecera actualizada = buscarReserva(idReserva);
        actualizada.setEstado(ReservaCabecera.LIBERADO);
        cabeceras.save(actualizada);
        marcarItems(idReserva, ReservaCabecera.LIBERADO);
        return aResponse(actualizada);
    }

    @Transactional(readOnly = true)
    public List<AlertaResponse> listarAlertas() {
        return alertas.findAllByOrderByFechaDesc().stream()
                .map(InventarioService::aResponse)
                .toList();
    }

    private void marcarItems(Long idReserva, String estado) {
        List<Reserva> items = reservas.findByCabeceraIdOrderByIdAsc(idReserva);
        items.forEach(item -> item.setEstado(estado));
        reservas.saveAll(items);
    }

    private void evaluarAlerta(Long idProducto, Long idTienda) {
        inventarios.findByIdProductoAndIdTienda(idProducto, idTienda).ifPresent(this::evaluarAlerta);
    }

    /**
     * Persiste una alerta PENDIENTE por producto/tienda cuando el disponible
     * cae en o por debajo del minimo, sin duplicar pendientes. El evento
     * {@code stock.bajo} se publica solo al crear la alerta.
     */
    private void evaluarAlerta(Inventario inventario) {
        if (inventario.getStockDisponible() > inventario.getStockMinimo()) {
            return;
        }
        if (alertas.existsByIdProductoAndIdTiendaAndEstado(
                inventario.getIdProducto(), inventario.getIdTienda(), Alerta.PENDIENTE)) {
            return;
        }

        Alerta alerta = new Alerta();
        alerta.setIdProducto(inventario.getIdProducto());
        alerta.setIdTienda(inventario.getIdTienda());
        alerta.setStockActual(inventario.getStockDisponible());
        alertas.save(alerta);

        stockBajoPublisher.publicar(new StockBajoPublisher.EventoStockBajo(
                inventario.getIdProducto(),
                inventario.getIdTienda(),
                inventario.getStockDisponible(),
                inventario.getStockMinimo()));
    }

    private ReservaCabecera buscarReserva(Long idReserva) {
        return cabeceras.findById(idReserva).orElseThrow(() -> new ReservaNoEncontradaException(idReserva));
    }

    private Inventario buscar(Long idProducto, Long idTienda) {
        return inventarios.findByIdProductoAndIdTienda(idProducto, idTienda)
                .orElseThrow(() -> new InventarioNoEncontradoException(idProducto, idTienda));
    }

    private ReservaResponse aResponse(ReservaCabecera cabecera) {
        List<ReservaItemResponse> items = reservas.findByCabeceraIdOrderByIdAsc(cabecera.getId()).stream()
                .map(item -> new ReservaItemResponse(item.getIdProducto(), item.getIdTienda(), item.getCantidad()))
                .toList();
        return new ReservaResponse(
                cabecera.getId(),
                cabecera.getIdPedido(),
                cabecera.getEstado(),
                items,
                cabecera.getFecha());
    }

    private static InventarioResponse aResponse(Inventario inventario) {
        return new InventarioResponse(
                inventario.getIdProducto(),
                inventario.getIdTienda(),
                inventario.getStock(),
                inventario.getStockReservado(),
                inventario.getStockDisponible(),
                inventario.getStockMinimo());
    }

    private static AlertaResponse aResponse(Alerta alerta) {
        return new AlertaResponse(
                alerta.getId(),
                alerta.getIdProducto(),
                alerta.getIdTienda(),
                alerta.getStockActual(),
                alerta.getEstado(),
                alerta.getFecha());
    }
}
