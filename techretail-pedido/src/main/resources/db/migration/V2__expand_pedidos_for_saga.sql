-- Amplia pedidos y pedido_items para trazabilidad de la saga de compra (D2, D4, D6, D9, P5)
-- Compatible con PostgreSQL y H2 en modo PostgreSQL.

ALTER TABLE pedidos ALTER COLUMN estado TYPE VARCHAR(30);
ALTER TABLE pedidos ALTER COLUMN subtotal TYPE NUMERIC(12,2);
ALTER TABLE pedidos ALTER COLUMN igv TYPE NUMERIC(12,2);
ALTER TABLE pedidos ALTER COLUMN total TYPE NUMERIC(12,2);
ALTER TABLE pedidos ALTER COLUMN metodo_pago TYPE VARCHAR(20);

ALTER TABLE pedidos ADD COLUMN id_reserva BIGINT;
ALTER TABLE pedidos ADD COLUMN id_pago BIGINT;
ALTER TABLE pedidos ADD COLUMN referencia_pago VARCHAR(40);
ALTER TABLE pedidos ADD COLUMN ultimos4_tarjeta VARCHAR(4);
ALTER TABLE pedidos ADD COLUMN ruc_facturacion VARCHAR(11);
ALTER TABLE pedidos ADD COLUMN numero_factura VARCHAR(30);
ALTER TABLE pedidos ADD COLUMN clave_idempotencia VARCHAR(120);
ALTER TABLE pedidos ADD COLUMN motivo_estado VARCHAR(255);
ALTER TABLE pedidos ADD COLUMN fecha_actualizacion TIMESTAMP;

CREATE UNIQUE INDEX ux_pedidos_clave_idempotencia ON pedidos (clave_idempotencia);
CREATE INDEX ix_pedidos_id_cliente ON pedidos (id_cliente);

ALTER TABLE pedido_items ALTER COLUMN precio_unitario TYPE NUMERIC(12,2);
ALTER TABLE pedido_items ALTER COLUMN subtotal TYPE NUMERIC(12,2);
ALTER TABLE pedido_items ADD COLUMN id_tienda BIGINT NOT NULL DEFAULT 1;
ALTER TABLE pedido_items ADD COLUMN nombre_producto VARCHAR(150);

CREATE INDEX ix_pedido_items_id_pedido ON pedido_items (id_pedido);
