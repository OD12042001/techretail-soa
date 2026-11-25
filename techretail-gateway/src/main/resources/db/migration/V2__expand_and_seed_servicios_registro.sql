-- Alinea servicios_registro con el contrato UDDI (D10, P6) y siembra de forma
-- determinista los 10 microservicios del ecosistema TechRetail SOA.
-- Compatible con PostgreSQL y H2 en modo PostgreSQL.

ALTER TABLE servicios_registro ADD COLUMN descripcion VARCHAR(200);
ALTER TABLE servicios_registro ALTER COLUMN url TYPE VARCHAR(200);
ALTER TABLE servicios_registro ALTER COLUMN wsdl TYPE VARCHAR(200);
ALTER TABLE servicios_registro ALTER COLUMN estado TYPE VARCHAR(15);

INSERT INTO servicios_registro (nombre, url, descripcion, protocolo, formato, wsdl, version, estado) VALUES
    ('techretail-cliente', 'http://localhost:8081', 'Gestion de clientes y propiedad de cuenta', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-producto', 'http://localhost:8082', 'Catalogo de productos y categorias', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-pedido', 'http://localhost:8083', 'Orquestador de la saga de pedidos', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-pago', 'http://localhost:8084', 'Procesador determinista de pagos con idempotencia', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-inventario', 'http://localhost:8085', 'Control de stock, reservas atomicas y alertas', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-notificacion', 'http://localhost:8086', 'Consumidor AMQP de eventos y consulta de avisos', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-facturacion-sunat', 'http://localhost:8087/ws/facturacion', 'Emision SOAP contract-first de comprobantes SUNAT', 'SOAP', 'XML', 'http://localhost:8087/ws/facturacion?wsdl', '1.0', 'ACTIVO'),
    ('techretail-autenticacion', 'http://localhost:8088', 'Emision de JWT y administracion de roles', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-monitoreo', 'http://localhost:8089', 'Sondeo periodico de salud de los microservicios', 'REST', 'JSON', NULL, '1.0', 'ACTIVO'),
    ('techretail-gateway', 'http://localhost:8090', 'ESB / API Gateway, auditoria, registro UDDI y fachada SOAP', 'REST', 'JSON', NULL, '1.0', 'ACTIVO');
