-- P2: stock reservado y cabecera de reserva multi-item.
-- La V1 se conserva intacta: la reserva no descuenta `stock`, solo incrementa
-- `stock_reservado`; la confirmacion descuenta ambos y la liberacion solo
-- devuelve lo reservado.
ALTER TABLE inventarios ADD COLUMN stock_reservado INT NOT NULL DEFAULT 0;

CREATE TABLE reservas_cabecera (
    id BIGSERIAL PRIMARY KEY,
    id_pedido BIGINT NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'RESERVADO',
    fecha TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Una reserva de pedido agrupa varios items; el id publico es el de la cabecera.
ALTER TABLE reservas ADD COLUMN id_reserva BIGINT;
CREATE INDEX idx_reservas_id_reserva ON reservas (id_reserva);

-- Las alertas se consultan por producto/tienda para no duplicar pendientes.
CREATE INDEX idx_alertas_producto_tienda ON alertas (id_producto, id_tienda);
