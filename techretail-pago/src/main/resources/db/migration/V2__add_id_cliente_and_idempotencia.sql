-- P3: propiedad del pago e idempotencia.
--
-- id_cliente: se toma del claim JWT al registrar el pago y permite validar la
-- propiedad en las consultas. Un pago hecho por ADMIN queda en NULL.
--
-- ultimos4: unico dato de la tarjeta que se persiste. Las columnas
-- numero_tarjeta y titular de la V1 quedan siempre NULL porque el servicio
-- nunca escribe el PAN ni el titular.
--
-- clave_idempotencia: clave estable por intento de cobro. Si el cliente no
-- envia la cabecera Idempotency-Key se usa PEDIDO-<idPedido>.
ALTER TABLE pagos ADD COLUMN id_cliente BIGINT;
ALTER TABLE pagos ADD COLUMN ultimos4 VARCHAR(4);
ALTER TABLE pagos ADD COLUMN clave_idempotencia VARCHAR(100);

CREATE UNIQUE INDEX ux_pagos_clave_idempotencia ON pagos (clave_idempotencia);
CREATE INDEX ix_pagos_id_pedido ON pagos (id_pedido);
CREATE INDEX ix_pagos_id_cliente ON pagos (id_cliente);
