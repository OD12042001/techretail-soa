-- Idempotencia por evento y correlacion con el pedido/cliente (S38).
-- evento_id queda nullable para migrar una tabla existente sin backfill; el
-- indice unico protege contra entregas duplicadas. PostgreSQL y H2 permiten
-- varios NULL en un indice unico.
ALTER TABLE notificaciones ADD COLUMN evento_id VARCHAR(120);
ALTER TABLE notificaciones ADD COLUMN id_cliente BIGINT;
ALTER TABLE notificaciones ADD COLUMN id_pedido BIGINT;

CREATE UNIQUE INDEX ux_notificaciones_evento_id ON notificaciones (evento_id);
CREATE INDEX ix_notificaciones_id_cliente ON notificaciones (id_cliente);
