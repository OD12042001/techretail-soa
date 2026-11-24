package com.techretail.techretail_pedido.pedido;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad raiz del pedido y su estado en la saga de compra (D2, D4, D6, D9).
 *
 * <p>Nunca almacena PAN, CVV ni titular de tarjeta: solo conserva el id y la
 * referencia del pago junto con los ultimos 4 digitos devueltos por Pago.</p>
 */
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_cliente", nullable = false)
    private Long idCliente;

    @Column(name = "id_tienda")
    private Long idTienda;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "igv", nullable = false, precision = 12, scale = 2)
    private BigDecimal igv;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "metodo_pago", length = 20)
    private String metodoPago;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "id_reserva")
    private Long idReserva;

    @Column(name = "id_pago")
    private Long idPago;

    @Column(name = "referencia_pago", length = 40)
    private String referenciaPago;

    @Column(name = "ultimos4_tarjeta", length = 4)
    private String ultimos4Tarjeta;

    @Column(name = "ruc_facturacion", length = 11)
    private String rucFacturacion;

    @Column(name = "numero_factura", length = 30)
    private String numeroFactura;

    @Column(name = "clave_idempotencia", length = 120)
    private String claveIdempotencia;

    @Column(name = "motivo_estado", length = 255)
    private String motivoEstado;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<PedidoItem> items = new ArrayList<>();

    protected Pedido() {
    }

    public Pedido(
            Long idCliente,
            Long idTienda,
            String estado,
            BigDecimal subtotal,
            BigDecimal igv,
            BigDecimal total,
            String metodoPago,
            String claveIdempotencia,
            LocalDateTime fechaCreacion) {
        this.idCliente = idCliente;
        this.idTienda = idTienda;
        this.estado = estado;
        this.subtotal = subtotal;
        this.igv = igv;
        this.total = total;
        this.metodoPago = metodoPago;
        this.claveIdempotencia = claveIdempotencia;
        this.fechaCreacion = fechaCreacion;
        this.fechaActualizacion = fechaCreacion;
    }

    public void agregarItem(PedidoItem item) {
        item.asignarPedido(this);
        this.items.add(item);
    }

    public Long getId() {
        return id;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public Long getIdTienda() {
        return idTienda;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getIgv() {
        return igv;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public Long getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(Long idReserva) {
        this.idReserva = idReserva;
    }

    public Long getIdPago() {
        return idPago;
    }

    public void setIdPago(Long idPago) {
        this.idPago = idPago;
    }

    public String getReferenciaPago() {
        return referenciaPago;
    }

    public void setReferenciaPago(String referenciaPago) {
        this.referenciaPago = referenciaPago;
    }

    public String getUltimos4Tarjeta() {
        return ultimos4Tarjeta;
    }

    public void setUltimos4Tarjeta(String ultimos4Tarjeta) {
        this.ultimos4Tarjeta = ultimos4Tarjeta;
    }

    public String getRucFacturacion() {
        return rucFacturacion;
    }

    public void setRucFacturacion(String rucFacturacion) {
        this.rucFacturacion = rucFacturacion;
    }

    public String getNumeroFactura() {
        return numeroFactura;
    }

    public void setNumeroFactura(String numeroFactura) {
        this.numeroFactura = numeroFactura;
    }

    public String getClaveIdempotencia() {
        return claveIdempotencia;
    }

    public String getMotivoEstado() {
        return motivoEstado;
    }

    public void setMotivoEstado(String motivoEstado) {
        this.motivoEstado = motivoEstado;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public List<PedidoItem> getItems() {
        return items;
    }
}
