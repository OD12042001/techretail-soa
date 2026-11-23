package com.techretail.techretail_inventario.inventario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cabecera de una reserva de pedido (V2). El {@code id} es el
 * {@code idReserva} que consume el orquestador.
 */
@Entity
@Table(name = "reservas_cabecera")
public class ReservaCabecera {

    public static final String RESERVADO = "RESERVADO";
    public static final String CONFIRMADO = "CONFIRMADO";
    public static final String LIBERADO = "LIBERADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_pedido", nullable = false)
    private Long idPedido;

    @Column(nullable = false, length = 12)
    private String estado = RESERVADO;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @OneToMany(mappedBy = "cabecera", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Reserva> items = new ArrayList<>();

    @PrePersist
    void completarFecha() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }

    public void agregarItem(Reserva item) {
        item.setCabecera(this);
        items.add(item);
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public List<Reserva> getItems() {
        return items;
    }
}
