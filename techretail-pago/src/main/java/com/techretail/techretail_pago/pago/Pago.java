package com.techretail.techretail_pago.pago;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Pago simulado persistido en {@code pagos} (D6).
 *
 * <p>El PAN completo, el vencimiento, el CVV y el titular nunca llegan a esta
 * entidad: solo se guardan los ultimos cuatro digitos. Las columnas
 * {@code numero_tarjeta} y {@code titular} de la V1 quedan siempre en NULL y no
 * se mapean aqui a proposito.</p>
 */
@Entity
@Table(name = "pagos")
public class Pago {

    public static final String APROBADO = "APROBADO";
    public static final String RECHAZADO = "RECHAZADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_pedido", nullable = false)
    private Long idPedido;

    @Column(name = "id_cliente")
    private Long idCliente;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "metodo_pago", nullable = false, length = 15)
    private String metodoPago;

    @Column(name = "ultimos4", length = 4)
    private String ultimos4;

    @Column(nullable = false, length = 15)
    private String estado;

    @Column(length = 50)
    private String operacion;

    @Column(name = "clave_idempotencia", length = 100)
    private String claveIdempotencia;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @PrePersist
    void completarFecha() {
        if (fecha == null) {
            // Precision de segundos: el contrato la muestra asi y evita que un
            // reintento idempotente devuelva una fecha distinta por el redondeo
            // de la base de datos.
            fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Long idPedido) {
        this.idPedido = idPedido;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Long idCliente) {
        this.idCliente = idCliente;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public String getUltimos4() {
        return ultimos4;
    }

    public void setUltimos4(String ultimos4) {
        this.ultimos4 = ultimos4;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getOperacion() {
        return operacion;
    }

    public void setOperacion(String operacion) {
        this.operacion = operacion;
    }

    public String getClaveIdempotencia() {
        return claveIdempotencia;
    }

    public void setClaveIdempotencia(String claveIdempotencia) {
        this.claveIdempotencia = claveIdempotencia;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
