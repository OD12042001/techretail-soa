-- P3: correlacion de la factura con el pedido que la origino (D9).
--
-- id_pedido es opcional en el contrato SOAP (minOccurs="0"): una factura
-- emitida sin pedido queda con NULL.
ALTER TABLE facturas ADD COLUMN id_pedido BIGINT;

CREATE INDEX ix_facturas_id_pedido ON facturas (id_pedido);

-- El numero se deriva del id y debe ser unico; el indice lo garantiza.
CREATE UNIQUE INDEX ux_facturas_numero_factura ON facturas (numero_factura);
