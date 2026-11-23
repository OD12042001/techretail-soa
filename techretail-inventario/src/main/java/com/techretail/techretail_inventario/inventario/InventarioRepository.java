package com.techretail.techretail_inventario.inventario;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso al stock con operaciones atomicas.
 *
 * <p>La reserva, la liberacion, la confirmacion y el ajuste son updates
 * condicionales: la base decide si hay disponible en una sola sentencia, sin
 * leer-modificar-escribir en Java. El mismo JPQL funciona en H2 (modo
 * PostgreSQL) y en PostgreSQL. {@code clearAutomatically} evita que el
 * contexto de persistencia devuelva el stock anterior.</p>
 */
public interface InventarioRepository extends JpaRepository<Inventario, Long> {

    Optional<Inventario> findByIdProductoAndIdTienda(Long idProducto, Long idTienda);

    boolean existsByIdProductoAndIdTienda(Long idProducto, Long idTienda);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventario i
               set i.stockReservado = i.stockReservado + :cantidad
             where i.idProducto = :idProducto
               and i.idTienda = :idTienda
               and i.stock - i.stockReservado >= :cantidad
            """)
    int reservar(@Param("idProducto") Long idProducto, @Param("idTienda") Long idTienda,
            @Param("cantidad") int cantidad);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventario i
               set i.stockReservado = i.stockReservado - :cantidad
             where i.idProducto = :idProducto
               and i.idTienda = :idTienda
               and i.stockReservado >= :cantidad
            """)
    int liberar(@Param("idProducto") Long idProducto, @Param("idTienda") Long idTienda,
            @Param("cantidad") int cantidad);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventario i
               set i.stock = i.stock - :cantidad,
                   i.stockReservado = i.stockReservado - :cantidad
             where i.idProducto = :idProducto
               and i.idTienda = :idTienda
               and i.stockReservado >= :cantidad
               and i.stock >= :cantidad
            """)
    int confirmar(@Param("idProducto") Long idProducto, @Param("idTienda") Long idTienda,
            @Param("cantidad") int cantidad);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Inventario i
               set i.stock = :stock,
                   i.stockMinimo = :stockMinimo
             where i.idProducto = :idProducto
               and i.idTienda = :idTienda
               and i.stockReservado <= :stock
            """)
    int ajustar(@Param("idProducto") Long idProducto, @Param("idTienda") Long idTienda,
            @Param("stock") int stock, @Param("stockMinimo") int stockMinimo);
}
