-- D5: vinculo logico entre la cuenta y el cliente de negocio de db_cliente.
-- No hay FK entre bases (Database per Service): la integridad se valida en el
-- servicio que asigna el valor. La columna es nullable porque las cuentas
-- ADMIN/EMPLEADO no representan a un cliente.
ALTER TABLE usuarios ADD COLUMN id_cliente BIGINT;
