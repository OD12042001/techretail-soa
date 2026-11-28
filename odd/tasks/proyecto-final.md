# TechRetail SOA — Proyecto final (P1–P7)

Objetivo: cerrar el proyecto final de Arquitectura Orientada al Servicio sobre los 10 módulos independientes de TechRetail, manteniendo la suite 100 % ejecutable sin Docker y sin romper lo ya entregado en los Avances 1–3.

- Rama de trabajo: `feature/proyecto-final` (creada con los cuatro commits de P1).
- Estrategia de entrega: fases P1 → P7, con commits por unidad de trabajo y PR encadenados si el diff supera ~400 líneas.
- Runner único: `.\scripts\test-all.ps1` (Maven Wrapper por módulo, perfil `test`, H2 en memoria, sin Docker).
- Estado actual: Fases **P1 → P7B completadas al 100 %** en `feature/proyecto-final` (**321** tests automatizados sin Docker, **92** requests / **179** aserciones Newman E2E, **10/10** servicios reportando trazas en Jaeger y **0** alertas High/Medium/Low en OWASP ZAP).

## Decisiones congeladas (D1–D14)

| ID | Decisión aprobada |
| --- | --- |
| D1 | Mantener Spring Boot 4.1.1 / Java 21 y los 10 módulos Maven independientes. No se introduce un reactor padre ni una librería compartida: la seguridad se replica por servicio para preservar el aislamiento del estilo SOA. |
| D2 | `techretail-pedido` es el orquestador del proceso de compra. Llama por HTTP (OpenFeign o `RestClient`) a Producto, Inventario, Pago y Facturación SOAP. El gateway solo enruta, aplica seguridad de borde y audita. |
| D3 | Las llamadas servicio-a-servicio usan rutas `/internal/**` autenticadas con `X-Service-Key`. No se reutiliza el JWT de un CLIENTE para invocar operaciones con roles elevados. |
| D4 | El total del pedido se calcula en el servidor con los precios vigentes de Producto. El IGV está incluido en el precio mostrado. El cliente nunca envía precios ni totales. |
| D5 | Propiedad de recursos: un CLIENTE solo accede a sus propios pedidos, pagos y datos. ADMIN/EMPLEADO acceden según rol. El claim `idCliente` se agrega al JWT en P2. |
| D6 | Pago simulado determinístico. Nunca se persiste el PAN ni el CVV: solo los últimos 4 dígitos y una referencia. |
| D7 | Inventario con reserva, confirmación y liberación de stock, con bloqueo optimista. Si no hay stock, responde 409 con un cuerpo de error estable. |
| D8 | Mensajería con RabbitMQ sobre un topic exchange `techretail.eventos`, colas durables por consumidor y reintentos acotados. `techretail-pago` agrega `spring-boot-starter-amqp` cuando implemente sus eventos. |
| D9 | Facturación es SOAP contract-first; se implementa un mock de SUNAT. `idPedido` es opcional en el contrato para correlacionar. Pedido llama en forma sincrónica y publica el evento de facturación. |
| D10 | Registro de servicios simple (UDDI-like) en `db_esb` sobre `servicios_registro`. `GET /api/registro/servicios` es público; publicar/modificar es ADMIN. El gateway no enruta ese prefijo: lo atiende localmente. |
| D11 | Observabilidad en los 10 módulos: Actuator `/actuator/health`, trazas OpenTelemetry a Jaeger y logs rotados. Monitoreo sondea los 10 servicios. |
| D12 | Spike de compatibilidad de OpenFeign con Boot 4.1.1 antes de construir la orquestación. Si hay conflicto, se usa `RestClient` manteniendo las mismas interfaces. Resultado P1: OpenFeign 5.0.3 es compatible; no se aplica fallback. |
| D13 | La gestión mínima de usuarios/roles (`GET /api/usuarios`, `PUT /api/usuarios/{id}/rol`) se expone bajo `/api/usuarios/**` y exige estrictamente rol ADMIN. Nunca bajo el prefijo público `/api/auth/**`. |
| D14 | springdoc-openapi 3.1.0 en los servicios REST nuevos (cliente ya lo tiene). Contratos congelados antes de implementar y colección Postman final al cierre. |

## Specs de P1

- **S1 — Observabilidad.** Los 6 módulos en andamiaje (cliente, pedido, pago, inventario, notificacion, facturacion-sunat) incorporan `spring-boot-starter-actuator` y `spring-boot-starter-opentelemetry`, exponen `/actuator/health` e `/actuator/info`, y configuran trazas OTLP a Jaeger. Monitoreo puede consultar los 10 health sin token.
- **S2 — Seguridad JWT.** Los 6 módulos validan por sí mismos firma HS256, emisor, expiración y rol del catálogo. `/error`, `/actuator/health` y `/actuator/info` quedan públicos. Las reglas de rol replican el gateway: cliente/pedido/notificación autenticados; pago ADMIN/CLIENTE; inventario ADMIN/EMPLEADO; facturación `/ws/**` ADMIN/EMPLEADO. Los rechazos son JSON 401/403, sin HTTP Basic ni sesión.
- **S3 — Logging rotado.** Cada módulo tiene `logback-spring.xml` con consola y archivo rotado por tamaño/tiempo. El perfil `test` escribe solo consola; la carpeta `logs/` queda fuera de Git.
- **S4 — Contratos congelados.** `docs/contratos/contratos-p1.md` fija los DTO, errores, eventos, claims, cabecera interna y contrato SOAP. El XSD de facturación acepta `idPedido` opcional.
- **S5 — springdoc.** pedido, pago, inventario y notificación incorporan `springdoc-openapi-starter-webmvc-ui` 3.1.0. cliente ya lo tiene; facturación queda fuera por ser SOAP.
- **S6 — Cierre ZAP.** producto mapea `DataIntegrityViolationException` a 409 y rechaza caracteres nulos (0x00) con 400. gateway y producto emiten `Cross-Origin-Resource-Policy: same-origin` en respuestas normales y en rechazos de seguridad.
- **S7 — Runner de pruebas.** `scripts/test-all.ps1` ejecuta los 10 módulos con su wrapper, resume resultados y devuelve exit code 1 si alguno falla. No requiere Docker.
- **S8 — Sin regresiones.** La suite existente (127 pruebas) sigue verde; se agregan pruebas de seguridad, health, CORP y validación ZAP. No se hacen commits en esta sesión.
- **S9 — Spike OpenFeign.** Verificado en P1: `spring-cloud-starter-openfeign:5.0.3` + `@EnableFeignClients` levanta contexto en Boot 4.1.1. No se requiere `RestClient`.
- **S10 — Alcance.** P1 no implementa endpoints de negocio de los servicios en andamiaje; solo fundaciones, contratos y cierre de hallazgos.

## Specs de P2

- **S11 — D5 (idCliente).** `techretail-autenticacion` agrega la columna nullable `usuarios.id_cliente` con una migración `V2`; la entidad `Usuario` la mapea. El JWT incluye el claim `idCliente` solo cuando el usuario tiene valor; si es null, el claim no se emite. En P2 no hay endpoint público que asigne `idCliente`: las pruebas lo fijan por repositorio.
- **S12 — D13 (usuarios/roles).** `GET /api/usuarios` y `PUT /api/usuarios/{id}/rol` viven bajo `/api/usuarios/**` y exigen estrictamente `ADMIN` en autenticación y en el gateway. Rol fuera del catálogo → `400`; usuario inexistente → `404`; sin token → `401`; rol insuficiente → `403`.
- **S13 — Cliente (contrato V1/Avance2).** El contrato se alinea con la V1 y el Avance2: entrada `{nombres, tipoDocumento, numeroDocumento, email, telefono, direccion, ciudad}`; salida con `idCliente`, `fechaRegistro` y `estado`. `email` y `numeroDocumento` son únicos: duplicado → `409`. `POST /api/clientes` responde `201`; `GET /api/clientes/{id}` responde `200` o `404`; `PUT /api/clientes/{id}` actualiza y permite `estado=INACTIVO` como baja lógica.
- **S14 — Cliente (seguridad y propiedad).** `POST/PUT` y `GET /api/clientes` exigen `ADMIN` o `EMPLEADO`. `GET /api/clientes/{id}` permite `ADMIN`/`EMPLEADO` o el propio `CLIENTE` comparando el claim `idCliente`; si el token `CLIENTE` no trae `idCliente` o no coincide → `403`. Sin token → `401`.
- **S15 — Cliente (ruta interna).** `GET /internal/clientes/{id}` responde el cliente para llamadas servicio-a-servicio y exige `X-Service-Key`; sin cabecera o con valor distinto → `401` JSON. El gateway no enruta `/internal/**`.
- **S16 — Inventario (contrato V1/Avance2).** El contrato se alinea con la V1 y el Avance2: `idTienda` forma parte de la ruta y de los cuerpos. `POST /api/inventario` da de alta un stock `{idProducto, idTienda, stock, stockMinimo}`; duplicado `(idProducto, idTienda)` → `409`. `GET /api/inventario/{idProducto}/{idTienda}` devuelve `stock`, `stockReservado`, `stockDisponible` y `stockMinimo`. `PUT /api/inventario/{idProducto}/{idTienda}` ajusta `stock` y `stockMinimo`; `stock` no puede quedar por debajo de `stockReservado`.
- **S17 — Inventario (reserva atómica).** La reserva usa un update condicional `stock_reservado = stock_reservado + cantidad` con la guarda `stock - stock_reservado >= cantidad`, consistente en H2 modo PostgreSQL y PostgreSQL. Si algún ítem no alcanza, la transacción completa se revierte y responde `409` con `STOCK_INSUFICIENTE` y la lista de productos afectados.
- **S18 — Inventario (ciclo de reserva).** `POST /internal/inventario/reservas` responde `201` con `idReserva`, `idPedido`, `estado`, `items` y `fechaReserva`. `POST /internal/inventario/reservas/{id}/confirmar` y `/liberar` responden `200`; confirmar/liberar dos veces es idempotente; confirmar una reserva liberada (o liberar una confirmada) → `409`; reserva inexistente → `404`.
- **S19 — Inventario (alertas y stock.bajo).** Cuando `stock - stockReservado <= stockMinimo`, se persiste una alerta `PENDIENTE` por producto/tienda (sin duplicar pendientes). `GET /api/inventario/alertas` lista las alertas para `ADMIN`/`EMPLEADO`. La publicación de `stock.bajo` queda detrás de una interfaz `StockBajoPublisher` con implementación no-op por defecto, mockeable en tests y reemplazable por RabbitMQ en P4.
- **S20 — Seguridad interna.** `/internal/**` en cliente e inventario exige `X-Service-Key` (`techretail.internal.service-key`); sin cabecera o con valor distinto → `401` JSON. Un JWT de CLIENTE no se reutiliza para llamadas internas. El gateway no enruta `/internal/**`.
- **S21 — Pruebas.** Se agregan pruebas de controller, persistencia, seguridad, error dispatch, duplicados `409`, propiedad por `idCliente`, `409 STOCK_INSUFICIENTE`, liberación/confirmación idempotente, alertas y concurrencia. La suite sigue corriendo 100 % sin Docker: H2 en modo PostgreSQL y sin listeners de RabbitMQ.
- **S22 — Cierre.** Se actualiza este documento, se ejecuta `.\scripts\test-all.ps1` y se reportan los 10 módulos, el conteo de tests y los riesgos. No se hacen commits de P2 en esta sesión.

## Specs de P3

> Replanificación efectiva: el roadmap original agrupaba Producto+Inventario en P3, Pedido+Pago en P4 y Facturación SOAP en P5. Producto e Inventario ya quedaron cerrados en P2, así que P3 ejecuta **Pago (D6)** y **Facturación SOAP (D9)** adelantando la parte de P4/P5 que no depende de Pedido ni de RabbitMQ. La instrucción del usuario manda sobre el orden del roadmap.

- **S23 — Pago (simulador determinista).** `POST /api/pagos` acepta `{idPedido, monto, metodo, numeroTarjeta, titular, vencimiento, cvv}` y responde `201`. La regla del mock es la del contrato congelado: tarjeta terminada en `0000` → `APROBADO`; terminada en `0001` → `RECHAZADO`; cualquier otra → `APROBADO`. El ejemplo del contrato (`4111111111110000` → `APROBADO`) se respeta.
- **S24 — Pago (sin PAN).** Solo se persiste `ultimos4`. Las columnas `numero_tarjeta` y `titular` de la V1 quedan siempre `NULL` porque la entidad no las mapea. La respuesta y los logs nunca contienen el PAN, el CVV ni el titular. Se comprueba con SQL directo en las pruebas.
- **S25 — Pago (idempotencia).** La clave es la cabecera `Idempotency-Key` si viene; si no, `PEDIDO-<idPedido>`. Repetir la clave con el mismo pedido y monto devuelve el pago existente con `200` (sin cobrar de nuevo); con otro pedido u otro monto → `409`. Además un pedido nunca acumula dos pagos `APROBADO`: un segundo intento que aprobaría devuelve el aprobado existente. Un pago `RECHAZADO` sí admite un nuevo intento con otra clave.
- **S26 — Pago (propiedad y roles).** `POST /api/pagos` exige `ADMIN` o `CLIENTE`; un `CLIENTE` sin claim `idCliente` recibe `403`. `GET /api/pagos/{id}` y `GET /api/pagos/pedido/{idPedido}` devuelven el pago o la lista de intentos solo al dueño (`idCliente` del claim) o a `ADMIN`; otro cliente → `403`; inexistente → `404`.
- **S27 — Pago (ruta interna y evento).** `GET /internal/pagos/{id}` y `GET /internal/pagos/pedido/{idPedido}` exigen `X-Service-Key` y no aplican claim. `PagoAprobadoPublisher` con `NoOpPagoAprobadoPublisher` por defecto deja listo `pago.aprobado` para RabbitMQ en P4.
- **S28 — Facturación (SOAP contract-first).** `@EnableWs` + `MessageDispatcherServlet` en `/ws/*`, `@Endpoint` con `@PayloadRoot(namespace="http://techretail.com/facturacion", localPart="FacturaRequest")`. El WSDL se publica en `/ws/facturacion.wsdl` y también en `/ws/facturacion?wsdl`. `idPedido` sigue siendo opcional.
- **S29 — Facturación (mock SUNAT y persistencia).** RUC terminado en `0` → `EMITIDA`, terminado en `1` → `RECHAZADA`, cualquier otro → `EMITIDA`. La factura se persiste en `facturas` en ambos casos con `numeroFactura` `F001-########` derivado del id y único. `V2` agrega `id_pedido` nullable con índice.
- **S30 — Facturación (SOAP Fault).** `ruc` que no sea 11 dígitos, `monto` no positivo o `descripcion` vacía producen un SOAP Fault de cliente con razón `Solicitud de factura invalida` y el detalle del campo en `<fac:detalle>`; no se persiste nada.
- **S31 — Facturación (seguridad).** `/ws/**` acepta JWT `ADMIN`/`EMPLEADO` **o** `X-Service-Key` (identidad sintética `ROLE_SERVICIO`) para que Pedido pueda emitir facturas en P5 sin reutilizar el JWT de un `CLIENTE`. Sin credenciales → `401`; `CLIENTE` → `403`; clave inválida → `401`. El WSDL tampoco es público.
- **S32 — Cierre de P3.** Se actualizan este documento y `docs/contratos/contratos-p1.md` solo donde P3 necesitó precisión, se ejecuta `.\scripts\test-all.ps1` y se reportan los 10 módulos, el conteo consolidado y los riesgos. **No se hacen commits de P3 en esta sesión.**

## Specs de P4

- **S33 — Envelope y serialización.** El exchange es `techretail.eventos` (topic, durable). El sobre JSON es `{eventId, tipo, version, timestamp, payload}`; `eventId` es un UUID, `version` empieza en `1` y `timestamp` es ISO-8601. Los mensajes se publican persistentes (`deliveryMode=PERSISTENT`) con `content-type: application/json`. La conversión es explícita con `JacksonJsonMessageConverter` (Jackson 3) y `DefaultJacksonJavaTypeMapper` con `TypePrecedence.INFERRED`: cada servicio tiene sus propias clases y el consumidor usa el tipo inferido de la firma del listener, sin acoplarse al nombre de clase del productor.
- **S34 — Topología de notificaciones.** Colas durables `techretail.notificaciones` (bindings `pedido.confirmado`, `pago.aprobado`) y `techretail.alertas` (binding `stock.bajo`). Ambas declaran dead-letter exchange `techretail.eventos.dlx` y routing key `techretail.dlq`; la DLQ durable es `techretail.dlq`.
- **S35 — Productor inventario.** `RabbitStockBajoPublisher` reemplaza a `NoOpStockBajoPublisher` y publica `stock.bajo` con payload `{idProducto, idTienda, stockActual, stockMinimo}`. El servicio de inventario no cambia su punto de extensión `StockBajoPublisher`.
- **S36 — Productor pago.** `techretail-pago` agrega `spring-boot-starter-amqp` y `spring-boot-starter-amqp-test`. `RabbitPagoAprobadoPublisher` reemplaza al NoOp y publica `pago.aprobado` con `{idPago, idPedido, monto, referencia, idCliente}`; `idCliente` es nullable (ADMIN). El perfil `test` desactiva listeners y health de Rabbit.
- **S37 — Productor pedido.** `PedidoConfirmadoPublisher` + `RabbitPedidoConfirmadoPublisher` publican `pedido.confirmado` con `{idPedido, idCliente, total, estado}`. Queda listo para que la saga de P5 lo invoque; en P4 no hay llamador de negocio.
- **S38 — Persistencia e idempotencia de notificación.** La migración `V2` agrega `evento_id` (nullable, índice único), `id_cliente` e `id_pedido` a `notificaciones`. La entidad, el repositorio y el servicio mapean los tres eventos. Un `evento_id` ya procesado se ignora limpiamente, sin excepción hacia la DLQ.
- **S39 — Consumidores.** `@RabbitListener` en `techretail.notificaciones` y `techretail.alertas`. El listener valida el sobre y el payload; un payload inválido o un tipo no soportado lanza excepción para que el mensaje termine en la DLQ. Las pruebas invocan los listeners directamente, sin broker.
- **S40 — API REST de notificaciones.** `GET /api/notificaciones` y `GET /api/notificaciones/{id}` exigen JWT. `ADMIN` y `EMPLEADO` ven todas; un `CLIENTE` ve solo las suyas comparando el claim `idCliente`; un `CLIENTE` sin claim recibe `403`; otro cliente recibe `403`; inexistente `404`; sin token `401`.
- **S41 — Pruebas P4.** Cada productor se prueba con `RabbitTemplate` mockeado verificando exchange, routing key, envelope y persistencia. Notificación se prueba con los tres eventos, duplicado por `evento_id`, payload inválido, controller, seguridad y topología declarativa. La suite sigue sin Docker.
- **S42 — Cierre de P4.** Se actualizan `docs/contratos/contratos-p1.md` (v3) y este documento, se ejecuta `.\scripts\test-all.ps1` y se reportan los 10 módulos, el conteo consolidado y los riesgos. **No se hacen commits de P4 en esta sesión.**

## Specs de P5

- **S43 — Cobro interno (`POST /internal/pagos`).** `techretail-pago` expone `POST /internal/pagos` protegido con `X-Service-Key` (`D3`), aceptando `idCliente` opcional e `Idempotency-Key` y reutilizando el simulador determinista (`D6`), `ultimos4` sin persistir PAN y la publicación de `pago.aprobado`.
- **S44 — Esquema y entidades de Pedido.** `V2__expand_pedidos_for_saga.sql` amplía `estado` a `VARCHAR(30)`, importes a `NUMERIC(12,2)` y agrega `id_reserva`, `id_pago`, `referencia_pago`, `ultimos4_tarjeta`, `ruc_facturacion`, `numero_factura`, `clave_idempotencia` (índice único), `motivo_estado`, `fecha_actualizacion` e `id_tienda`/`nombre_producto` en `pedido_items`, compatible con PostgreSQL y H2.
- **S45 — Clientes síncronos (OpenFeign + SOAP).** Clientes OpenFeign con timeouts acotados, `FeignErrorDecoder` e interceptor `X-Service-Key` exclusivo en rutas internas (`ClienteFeignClient`, `InventarioFeignClient`, `PagoFeignClient`) y sin credenciales en `ProductoFeignClient`. `HttpFacturacionSoapClient` envía SOAP 1.1 con `X-Service-Key` a `/ws/facturacion` y parsea con protección XXE.
- **S46 — Cálculo con IGV incluido (`D4`) e `idTienda`.** `POST /api/pedidos` ignora precios del cliente, consulta precios vigentes en Producto, asume `idTienda=1` si se omite por ítem y calcula `total = Σ(precio × cantidad)`, `subtotal = total / 1.18` (`HALF_UP`, 2 decimales) e `igv = total - subtotal`.
- **S47 — Saga de compra en 1 paso y compensaciones.** Secuencia: validar cliente `ACTIVO` → validar productos disponibles → persistir `PENDIENTE` y reservar stock (`409 STOCK_INSUFICIENTE` y pedido `CANCELADO` si no alcanza) → cobrar en Pago (si resulta `RECHAZADO` o falla, liberar reserva en Inventario y marcar `PAGO_RECHAZADO`) → confirmar reserva → emitir factura SOAP (si falla o devuelve `RECHAZADA`, conservar pago y stock confirmado y marcar `FACTURACION_PENDIENTE`) → en camino feliz marcar `FACTURADO` y publicar `pedido.confirmado`.
- **S48 — Resolución de RUC para Facturación SOAP.** Usa `ruc` explícito si viene en el pedido; si no, `cliente.numeroDocumento` cuando `tipoDocumento == RUC`; si el cliente tiene `DNI` o `CE`, usa `techretail.pedido.ruc-generico` (`20000000000`, terminado en `0` para que el mock SUNAT de `S29` devuelva `EMITIDA`).
- **S49 — Propiedad (`D5`), devolución (`D11`) y gestión de estado.** `GET /api/pedidos`, `GET /api/pedidos/{id}` y `POST /api/pedidos/{id}/devolucion` aplican propiedad por `idCliente` para `CLIENTE` y acceso completo para `ADMIN`/`EMPLEADO`. La devolución transiciona de `FACTURADO` → `DEVUELTO` (idempotente; otro estado → `409`). `PUT /api/pedidos/{id}/estado` es exclusivo `ADMIN`/`EMPLEADO`.
- **S50 — Pruebas sin Docker.** Pruebas de `POST /internal/pagos`, cliente SOAP con `MockRestServiceServer` + XXE, interceptor/decoder Feign, camino feliz, validaciones, compensaciones de stock/pago/SOAP, devolución, persistencia SQL y matriz de roles/propiedad.
- **S51 — Cierre de P5.** Actualizar `docs/contratos/contratos-p1.md` (v4) y este documento, ejecutar `.\scripts\test-all.ps1` (10/10 módulos sin Docker) y detenerse **sin hacer commits de P5** para revisión humana.

## Specs de P6

- **S52 — Catálogo UDDI sobre `JdbcTemplate` (`D10`).** `V2__expand_and_seed_servicios_registro.sql` agrega `descripcion`, amplía `url`/`wsdl`/`estado` y siembra de forma determinista los 10 microservicios del ecosistema en `db_esb.servicios_registro`.
- **S53 — Endpoints UDDI y seguridad dual.** `GET /api/registro/servicios` y `GET /api/registro/servicios/{nombre}` son públicos (`404` si no existe). `POST /api/registro/servicios` y `PUT /api/registro/servicios/{nombre}` exigen `ADMIN` o `X-Service-Key` (`ServiceKeyFilter` dual), validan URL `http`/`https` con host (`400`) y rechazan duplicados en `POST` con `409`. Ninguna ruta proxy intercepta `/api/registro/**`.
- **S54 — Fachada REST JSON ↔ SOAP XML (`D2`).** `POST /api/facturacion/boletas` en `techretail-gateway` exige `ADMIN` o `EMPLEADO`, valida la entrada JSON (`400`), construye el sobre SOAP 1.1 hacia `SERVICIO_FACTURACION_URL/ws/facturacion` con `X-Service-Key`, parsea la respuesta con protección XXE y traduce `SOAP-ENV:Client` Fault a `400` y fallos downstream/XXE a `502`, manteniendo `/ws/facturacion` y `/ws/facturacion.wsdl` como pass-through SOAP.
- **S55 — Simetría de seguridad y hardening `Location`/CORP.** `SecurityConfig` del Gateway restringe `PUT /api/pedidos/*/estado` y `/ws/facturacion.wsdl` a `ADMIN`/`EMPLEADO`. `LocationRewriteFilter` reescribe el origen interno de la cabecera `Location` en respuestas proxeadas hacia el origen público del Gateway. `Cross-Origin-Resource-Policy: same-origin` cubre respuestas normales y errores.
- **S56 — Apertura pública `GET` de Swagger/OpenAPI.** Los 6 servicios REST con `springdoc` (`cliente`, `producto`, `pedido`, `pago`, `inventario`, `notificacion`) permiten `GET` sin token a `/v3/api-docs`, `/v3/api-docs/**`, `/swagger-ui/**` y `/swagger-ui.html`, sin exponerlos a través del Gateway.
- **S57 — Pruebas sin Docker.** Pruebas de UDDI (`JdbcTemplate`/H2, roles, `X-Service-Key`, `409`, `400`, `404`), fachada SOAP (`MockRestServiceServer` + stub HTTP embebido), reescritura real de `Location` sobre proxy y `GET` vs `POST` en `/v3/api-docs`.
- **S58 — Cierre de P6.** Actualizar `docs/contratos/contratos-p1.md` (v5) y este documento, ejecutar `.\scripts\test-all.ps1` (10/10 módulos sin Docker) y detenerse **sin hacer commits de P6**; la colección Postman, E2E con Docker y ZAP quedan reservados para P7.

## Specs de P7A

- **S59 — Higiene de seguridad en los 10 servicios stateless.** Excluir `org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration` en las 10 clases `*Application` para suprimir el usuario/password generado por Spring Boot al arrancar. No se agrega `UserDetailsService` ni `AuthenticationManager`; la matriz 401/403 y los tests de seguridad deben permanecer intactos.
- **S60 — Scripts de arranque y parada de los 10 servicios.** `scripts/start-all.ps1` y `scripts/stop-all.ps1` con heap acotado `-Xmx224m`, `-Build` opcional, empaquetado automático si falta el `.jar`, `-StartInfra` opcional, logs y PIDs en `logs/run`, health-check de `/actuator/health` por servicio, parada por PID con `taskkill /T /F` y `-StopInfra` opcional. P7B debe poder arrancar todo con un solo comando.
- **S61 — Colección Postman final v2.1.0.** `docs/postman_collection/techretail-final.json` con 10 servicios, roles `ADMIN`/`EMPLEADO`/`CLIENTE`/sin token, saga completa (feliz, stock insuficiente, pago rechazado, rechazo SUNAT y devolución), fachada `/api/facturacion/boletas`, SOAP directo `/ws/facturacion`, UDDI, notificaciones, monitoreo, auditoría y hardening. JSON válido, aserciones y variables encadenadas; no sobrescribe `techretail-avance3.json` ni `techretail-completa.json`.
- **S62 — OpenAPI del borde actualizado.** `docs/zap/openapi-gateway.yaml` versión 2.0.0 con los 10 servicios, UDDI, fachada JSON-SOAP, SOAP directo, monitoreo, auditoría y health. Debe validar sin errores en Redocly; los warnings de `localhost`, licencia y operaciones públicas sin `4xx` se aceptan como decisiones de alcance.
- **S63 — WSDL fiel en `docs/wsdl/facturacion.wsdl`.** Capturado del endpoint real `/ws/facturacion.wsdl` con perfil `test` (H2, sin Docker), con el XSD embebido (`FacturaRequest`/`FacturaResponse`) y `soap:address` ajustado a `http://localhost:8087/ws/facturacion`. Se corrige la declaración XML y el comentario del XSD para evitar mojibake en el WSDL generado; el test temporal de captura se elimina.
- **S64 — Diagramas de proceso y comparativa.** `docs/diagramas/proceso-compra.mmd|png`, `proceso-devolucion.mmd|png`, `proceso-stock-bajo.mmd|png`, `as-is-vs-to-be.mmd|png`, `secuencia-esb-completa.mmd|png` y actualización de `orquestacion-componentes.mmd|png` a los 10 servicios, UDDI, fachada, RabbitMQ, Jaeger y una base de datos por servicio.
- **S65 — Cierre P7A sin Docker.** Actualizar este documento, ejecutar `.\scripts\test-all.ps1` sin Docker, confirmar 10/10 módulos y 321 tests, reportar los hashes de P6 y detenerse **sin commitear P7A**. Docker, ZAP, E2E y el informe final quedan para P7B.

## Specs de P7B

- **S66 — Consolidación Git de P7A y normalización de Newman.** Separar P7A en 3 commits lógicos (`chore(seguridad)`, `feat(ops)`, `docs(diagramas)`) tras garantizar que la colección `docs/postman_collection/techretail-final.json` registre la totalidad de sus validaciones dentro de bloques `pm.test(...)` y verifique el cuerpo JSON real de `POST /api/clientes` (`201 Created`).
- **S67 — Validación E2E en vivo con Docker, Newman y Jaeger.** Levantar `postgres`, `rabbitmq`, `jaeger` y los 10 servicios Java con `start-all.ps1`, ejecutar `techretail-final.json` con Newman (`0` fallos en requests y aserciones) y comprobar en `GET http://localhost:16686/api/services` que los 10 servicios reportan trazas OpenTelemetry.
- **S68 — Reescaneo activo OWASP ZAP y cierre de hallazgos.** Ejecutar `docs/zap/run-zap-scan.ps1` contra el Gateway `:8090` con el contrato `openapi-gateway.yaml` v2.0.0, verificando `0` alertas High, `0` Medium y `0` Low (`exit code 0`), y conservar los reportes reales en `docs/zap/reports/zap-report.{html,md,json,pdf}`.
- **S69 — Entregables académicos de Semana 18.** Redactar `docs/Informe_Final_TechRetail_SOA.md` y `docs/presentacion_final.md` (Marp `16:9`) con rutas relativas `diagramas/*.png`, métricas reales verificadas, comparativa As-Is/To-Be, procesos BPM/SOA, comparativa ZAP Avance 3 vs. Entrega Final y matriz de cumplimiento del sílabo, preservando intactos los documentos históricos de Avance 3.
- **S70 — Sincronización documental raíz y cierre Git en `feature/proyecto-final`.** Actualizar `README.md` y esta bitácora al estado final de los 10 servicios, consolidar P7B en commits lógicos con árbol de trabajo limpio y entregar los comandos exactos de exportación (`marp-cli` / `pandoc`) y de merge a `main`.

## Roadmap P1–P7

### P1 — Fundaciones transversales, contratos y cierre ZAP

- Actuator + OpenTelemetry en los 6 módulos pendientes.
- Seguridad JWT propia + `/error` permitido en los 6 módulos.
- Logback rotado en los 10 módulos.
- Contratos congelados y XSD con `idPedido` opcional.
- springdoc en los REST nuevos.
- Fix ZAP: 409/400 en producto y CORP en gateway/producto.
- `scripts/test-all.ps1`.
- Spike OpenFeign.
- **Valor:** elimina deuda transversal antes de escribir lógica de negocio.
- **Riesgo:** medio (toca seguridad y configuración de 6 módulos).
- **Pruebas:** contexto + health público + 401 en ruta protegida + validación de nulos + CORP + suite completa.

### P2 — Cliente, usuarios/roles y propiedad

- CRUD de clientes con email único y validaciones.
- `GET /api/usuarios`, `PUT /api/usuarios/{id}/rol` bajo `/api/usuarios/**` solo ADMIN.
- Claim `idCliente` en autenticación y validación de propiedad en cliente/pedido/pago.
- Contratos y pruebas de autorización por propietario.
- **Valor:** identidad de negocio completa y base para pedidos.
- **Riesgo:** alto (seguridad y datos personales).
- **Pruebas:** 401/403, propietario vs. ajeno, email duplicado 409, rol inválido 400.

### P3 — Producto integrado e inventario

- Consulta de producto por id para el orquestador.
- Inventario: stock, reserva, confirmación y liberación con bloqueo optimista.
- Eventos `inventario.reservado`, `inventario.confirmado`, `inventario.liberado`.
- **Valor:** control real de stock y base para pedidos.
- **Riesgo:** alto (concurrencia y consistencia).
- **Pruebas:** reserva concurrente, stock insuficiente 409, idempotencia de confirmación.

### P4 — Pedido, pago y mensajería

- Pedido: creación, cálculo de totales, estados e idempotencia.
- Orquestación con Producto, Inventario, Pago y Facturación.
- Pago simulado determinístico, sin PAN/CVV, con últimos 4.
- RabbitMQ: exchange, colas, publicación y consumo; `pago` agrega AMQP.
- **Valor:** proceso de compra funcional de punta a punta.
- **Riesgo:** alto (transacciones distribuidas y compensaciones).
- **Pruebas:** flujo feliz, pago rechazado, stock insuficiente, reintento idempotente, evento publicado.

### P5 — Facturación SOAP y notificaciones

- Endpoint SOAP real con `@Endpoint` y `@EnableWs` sobre el XSD.
- Mock SUNAT determinístico y correlación por `idPedido`.
- Notificación consume eventos y registra/envía notificaciones simuladas.
- **Valor:** cierra el proceso con comprobante y aviso al cliente.
- **Riesgo:** medio (contrato SOAP y consumo de eventos).
- **Pruebas:** `MockWebServiceClient`, XML válido/ inválido, evento de facturación, notificación registrada.

### P6 — Registro UDDI, gateway y documentación final

- `servicios_registro` con altas/bajas y `GET` público.
- Rutas del gateway completas y consistentes con los servicios.
- Colección Postman final y `docs/wsdl`.
- **Valor:** descubrimiento de servicios y entrega demostrable.
- **Riesgo:** medio (contratos y rutas).
- **Pruebas:** publicar como ADMIN, listar sin token, ruta inexistente 404, colección ejecutable.

### P7 — Endurecimiento, ZAP y cierre

- Re-scan ZAP y cierre de hallazgos.
- Métricas/trazas verificadas en Jaeger.
- Checklist final del PLAN y documentación de cierre.
- **Valor:** entrega lista para evaluación.
- **Riesgo:** medio (dependencias externas de infraestructura).
- **Pruebas:** suite completa, ZAP sin altos/medios, health de los 10, trazas visibles.

## Tasks de P1

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T1 | Crear este documento maestro | S1–S10 | inline | completada |
| T2 | Congelar contratos en `docs/contratos/contratos-p1.md` | S4 | inline | completada |
| T3 | Agregar Actuator/OTel/seguridad/springdoc a los 6 poms y properties | S1, S2, S5 | inline | completada |
| T4 | Copiar y adaptar seguridad JWT + `/error` en los 6 módulos | S2 | inline | completada |
| T5 | Agregar `logback-spring.xml` rotado a los 10 módulos y `logs/` a `.gitignore` | S3 | inline | completada |
| T6 | Agregar `idPedido` opcional al XSD de facturación | S4 | inline | completada |
| T7 | Fix ZAP en producto: 409 + rechazo de 0x00 + pruebas | S6 | inline | completada |
| T8 | CORP `same-origin` en gateway/producto + pruebas | S6 | inline | completada |
| T9 | Crear `scripts/test-all.ps1` | S7 | inline | completada |
| T10 | Ejecutar suite completa sin Docker y corregir regresiones | S8 | inline | completada |
| T11 | Informe final de P1 (archivos, tests, riesgos) | S8 | inline | completada |

## Tasks de P2

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T12 | Migración V2, entidad y claim `idCliente` en autenticación | S11 | inline | completada — `1379059` |
| T13 | Endpoints `/api/usuarios` + ruta/regla del gateway | S12 | inline | completada — `1379059` |
| T14 | Cliente: entidad, repositorio, DTOs, servicio, controller y baja lógica | S13, S14 | inline | completada — `e8fd6eb` |
| T15 | Cliente: filtro `X-Service-Key` y `/internal/clientes/{id}` | S15, S20 | inline | completada — `e8fd6eb` |
| T16 | Inventario: V2 `stock_reservado` + cabecera de reservas + entidades | S16, S17 | inline | completada — `9e5c5c9` |
| T17 | Inventario: endpoints públicos de alta, consulta y ajuste | S16 | inline | completada — `9e5c5c9` |
| T18 | Inventario: reserva atómica, confirmación, liberación y alertas | S17, S18, S19 | inline | completada — `9e5c5c9` |
| T19 | Inventario: filtro `X-Service-Key` y seguridad interna | S20 | inline | completada — `9e5c5c9` |
| T20 | Pruebas de concurrencia y cierre de inventario | S17, S21 | inline | completada — `9e5c5c9` |
| T21 | Actualizar `docs/contratos/contratos-p1.md` a v2 | S13, S16 | inline | completada — `da069f3` |
| T22 | Ejecutar `test-all.ps1`, actualizar este documento y reportar | S21, S22 | inline | completada — `da069f3` |

## Tasks de P3

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T23 | Pago: V2 (`id_cliente`, `ultimos4`, `clave_idempotencia`), entidad y repositorio | S24, S25 | inline | completada — `a6d41a7` |
| T24 | Pago: DTOs, `TarjetaSimulador`, servicio con idempotencia y propiedad | S23, S25, S26 | inline | completada — `a6d41a7` |
| T25 | Pago: controllers públicos e internos, `ApiExceptionHandler`, `ServiceKeyFilter` | S26, S27 | inline | completada — `a6d41a7` |
| T26 | Pago: `PagoAprobadoPublisher` + NoOp y claim `idCliente` en su JWT | S27 | inline | completada — `a6d41a7` |
| T27 | Pago: 23 pruebas de contrato, idempotencia, persistencia y seguridad | S23–S27 | inline | completada — `a6d41a7` |
| T28 | Facturación: V2 `id_pedido`, entidad `Factura` y repositorio | S29 | inline | completada — `19c303a` |
| T29 | Facturación: `WebServiceConfig`, `@EnableWs`, WSDL y `WsdlQueryFilter` | S28 | inline | completada — `19c303a` |
| T30 | Facturación: `FacturaService`, endpoint SOAP y resolución de SOAP Fault | S29, S30 | inline | completada — `19c303a` |
| T31 | Facturación: `ServiceKeyFilter` dual y reglas de `/ws/**` | S31 | inline | completada — `19c303a` |
| T32 | Facturación: 10 pruebas de endpoint + 10 de seguridad/WSDL | S28–S31 | inline | completada — `19c303a` |
| T33 | Actualizar contratos y este documento; `test-all.ps1` y reporte | S32 | inline | completada — `239c28d` |

## Tasks de P4

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T34 | Documentar specs y tareas de P4 en este documento | S33–S42 | inline | completada |
| T35 | Envelope + config AMQP + productor `stock.bajo` en inventario y tests | S33, S35, S41 | inline | completada — `893e515` |
| T36 | AMQP en pago + productor `pago.aprobado` + props de test + tests | S33, S36, S41 | inline | completada — `893e515` |
| T37 | Productor `pedido.confirmado` en pedido + tests | S33, S37, S41 | inline | completada — `893e515` |
| T38 | Notificación: V2, entidad y repositorio | S38 | inline | completada — `90664a1` |
| T39 | Notificación: topología, listener, DLQ/reintentos, idempotencia y tests | S34, S38, S39, S41 | inline | completada — `90664a1` |
| T40 | Notificación: controller, seguridad JWT y tests | S40, S41 | inline | completada — `90664a1` |
| T41 | Contratos v3, suite completa y cierre de P4 | S42 | inline | completada — `a61f28e` |

## Tasks de P5

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T42 | Documentar specs y tareas de P5 en este documento | S43–S51 | inline | completada — `8ff7b22` |
| T43 | Pago: `POST /internal/pagos` con `idCliente`, `Idempotency-Key` y tests | S43, S50 | inline | completada — `1c7fe5d` |
| T44 | Pedido: migración `V2`, entidades `Pedido`/`PedidoItem` y repositorio | S44 | inline | completada — `886a873` |
| T45 | Pedido: clientes OpenFeign (`X-Service-Key` + `ErrorDecoder`) y cliente SOAP | S45 | inline | completada — `886a873` |
| T46 | Pedido: orquestador de la saga, cálculo IGV, compensaciones y RUC | S46, S47, S48 | inline | completada — `886a873` |
| T47 | Pedido: controller REST, devolución (`DEVUELTO`), `PUT /estado` y claim `idCliente` | S49 | inline | completada — `886a873` |
| T48 | Pedido: suite de pruebas sin Docker (SOAP, Feign, saga, SQL y propiedad) | S50 | inline | completada — `886a873` |
| T49 | Contratos v4, `test-all.ps1` y reporte de cierre sin commits | S51 | inline | completada — `8ff7b22` |

## Tasks de P6

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T50 | Documentar specs y tareas de P6 en este documento | S52–S58 | inline | completada — `111f66f` |
| T51 | Gateway: migración `V2` + seed de 10 servicios, repositorio `JdbcTemplate`, servicio y controller UDDI + tests | S52, S53, S57 | inline | completada — `3021b39` |
| T52 | Gateway: fachada `POST /api/facturacion/boletas` (JSON ↔ SOAP 1.1 sin XXE) + tests con stub HTTP | S54, S57 | inline | completada — `3021b39` |
| T53 | Gateway: simetría `PUT /api/pedidos/*/estado`, `LocationRewriteFilter`, `/ws/facturacion.wsdl` y CORP + tests | S55, S57 | inline | completada — `3021b39` |
| T54 | Servicios REST: apertura pública `GET` de `/v3/api-docs/**` y `/swagger-ui/**` + prueba | S56, S57 | inline | completada — `56b6870` |
| T55 | Contratos v5, `test-all.ps1` y reporte de cierre sin commits | S58 | inline | completada — `111f66f` |

## Tasks de P7A

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T56 | Excluir `UserDetailsServiceAutoConfiguration` en las 10 clases `*Application` y validar seguridad | S59 | inline | completada — `3aec3e3` |
| T57 | `scripts/start-all.ps1` y `scripts/stop-all.ps1` con heap, `-Build`, health-check y PIDs | S60 | inline | completada — `4f06adf` |
| T58 | Generar `docs/postman_collection/techretail-final.json` v2.1.0 y validar JSON/estructura | S61 | inline | completada — `4f06adf` |
| T59 | Actualizar `docs/zap/openapi-gateway.yaml` a los 10 servicios, UDDI y fachada | S62 | inline | completada — `4f06adf` |
| T60 | Capturar WSDL real, ajustar `soap:address`, guardar `docs/wsdl/facturacion.wsdl` y eliminar test temporal | S63 | inline | completada — `3aec3e3`, `4f06adf` |
| T61 | Crear diagramas de compra, devolución, stock bajo, As-Is/To-Be y secuencia ESB; actualizar componentes | S64 | inline | completada — `51745ad` |
| T62 | Actualizar este documento y ejecutar `.\scripts\test-all.ps1` sin Docker | S65 | inline | completada — `51745ad` |
| T63 | Reportar hashes de P6, artefactos y conteo de tests | S65 | inline | completada — `51745ad` |

## Tasks de P7B

| ID | Tarea | Specs | Ruta | Estado |
| --- | --- | --- | --- | --- |
| T64 | Envolver las 179 aserciones de `techretail-final.json` en `pm.test(...)` y consolidar P7A en 3 commits | S66 | inline | completada — `3aec3e3`, `4f06adf`, `51745ad` |
| T65 | Validación E2E en vivo con Docker: Newman (92 requests / 179 assertions) y Jaeger (10/10 servicios) | S67 | inline | completada |
| T66 | Reescaneo OWASP ZAP contra `:8090` (133 URLs, `120 PASS`, `0` alertas High/Medium/Low) y reportes en `docs/zap/reports/` | S68 | inline | completada — `889a713` |
| T67 | Redactar `docs/Informe_Final_TechRetail_SOA.md` y `docs/presentacion_final.md` (Marp 14 slides) | S69 | inline | completada |
| T68 | Actualizar `README.md` y esta bitácora, y cerrar P7B en commits lógicos con working tree limpio | S70 | inline | completada |

## Log

### L1 — Pedido original (verbatim)

Hola. Vamos a aprobar el plan maestro de desarrollo y ejecutar la Fase P1 (Fundaciones transversales, contratos y cierre de ZAP) del proyecto TechRetail SOA.

OBJETIVO CLARO
Confirmar las decisiones técnicas D1–D14 y el orden P1–P7, generar el documento de seguimiento odd/tasks/proyecto-final.md y ejecutar únicamente la Fase P1: habilitar observabilidad, seguridad JWT, logging rotado, contratos congelados, script maestro de pruebas y cierre de los hallazgos de OWASP ZAP, manteniendo los 127+ tests en verde sin Docker.

CONTEXTO Y AVANCES PREVIOS

Proyecto y Stack: TechRetail SOA (Spring Boot 4.1.1, Java 21, PostgreSQL en puerto 5433, RabbitMQ, Jaeger/OpenTelemetry, Spring Cloud 2025.1.3).

Estado actual: Auditoría completa finalizada sobre main limpio con 127 pruebas en verde (115 en los 4 módulos funcionales + 12 de contexto en los 6 en andamiaje). Avance 3 ya entregado.

Indicaciones o restricciones clave: La suite completa debe seguir corriendo 100% sin Docker (auto-startup=false para RabbitMQ en tests, mocks para Feign/RestClient, MockWebServiceClient para SOAP y H2 compatible con PostgreSQL). No hacer commits automáticos ni avanzar a P2 hasta validar P1.

RESPUESTAS Y DECISIONES TÉCNICAS

[Decisiones D1 a D14]: Aprobadas todas tus recomendaciones tal como las planteaste, junto con el orden de fases P1 → P7.

[Precisión sobre D13]: Los endpoints mínimos de gestión de usuarios/roles (GET /api/usuarios, PUT /api/usuarios/{id}/rol) deben exponerse bajo /api/usuarios/** protegidos estrictamente con rol ADMIN, nunca bajo el prefijo público /api/auth/**.

[Precisión sobre D12 y Spike]: Verifica en P1 la compatibilidad real de OpenFeign con Spring Boot 4.1.1; si da conflictos, aplica directamente el fallback con RestClient manteniendo las mismas interfaces.

[Cierre de ZAP en P1]: Asegura el manejo de DataIntegrityViolationException (mapeado a 409/400), el rechazo limpio de caracteres nulos (0x00) en techretail-producto y la cabecera Cross-Origin-Resource-Policy: same-origin.

INSTRUCCIONES Y REGLAS DE EJECUCIÓN

Revisa los archivos de configuración y la estructura actual de los 10 módulos antes de aplicar cambios en P1.

Paso 1: Crea odd/tasks/proyecto-final.md documentando el plan P1–P7, las decisiones D1–D14 congeladas y los criterios de aceptación.

Paso 2: Ejecuta la Fase P1 sobre los archivos correspondientes (Actuator + OTel en los 6 módulos pendientes, seguridad JWT + /error permitido, logback-spring.xml rotado sin ensuciar el repo en tests, contratos congelados + XSD con idPedido opcional, springdoc, fix ZAP en producto/gateway y scripts/test-all.ps1).

Mantenme informado del progreso paso a paso, especialmente del resultado del spike de OpenFeign.

Al finalizar P1, ejecuta .\scripts\test-all.ps1 para verificar que los 10 módulos compilan y pasan todas sus pruebas sin Docker.

Detente al terminar P1 (sin hacer commits todavía) y preséntame el resumen de archivos modificados, el conteo final de tests en verde y cualquier riesgo detectado antes de aprobar el commit y pasar a P2.

Por favor, confirma que leíste la estructura y el contexto, y dame un resumen breve del plan de trabajo antes de empezar.

### L2 — Decisiones y spike

- D1–D14 aprobadas; D13 exige `/api/usuarios/**` solo ADMIN; D12 exige spike previo.
- Spike OpenFeign: `spring-cloud-starter-openfeign:5.0.3` resuelve contra Boot 4.1.1. Se creó un `@EnableFeignClients` temporal con un cliente `url=` y el contexto de `techretail-pedido` levantó en verde. El archivo temporal se eliminó; no hay cambios en Git por el spike.
- Conclusión: se usará OpenFeign en P4; no se aplica el fallback `RestClient`.

### L3 — Implementación P1 y verificación por módulo

Implementado:

- `docs/contratos/contratos-p1.md` con DTO, errores, JWT, cabecera interna, eventos, SOAP, UDDI y matriz de seguridad.
- 6 poms con Actuator, OpenTelemetry, Spring Security, jjwt y springdoc (excepto facturación, que es SOAP); properties con JWT, `X-Service-Key`, health y OTLP.
- 6 paquetes `seguridad` completos (JwtService, JwtProperties, JwtClaims, Rol, filtro, entry point, access denied, ApiErrorWriter, SecurityConfig) con `/error`, health e info públicos y reglas de rol alineadas al gateway.
- `logback-spring.xml` en los 10 módulos: consola en `test`, consola + archivo rotado fuera de `test`; `logs/` agregado a `.gitignore`.
- `idPedido` opcional (`xs:long`, `minOccurs=0`) en el XSD de facturación.
- producto: `DataIntegrityViolationException` → 409 y `@Pattern` contra 0x00 en nombre/descripción de producto y categoría.
- gateway y producto: CORP `same-origin` en respuestas normales y en rechazos de seguridad.
- `scripts/test-all.ps1` con resumen y exit code.

Verificación individual (sin Docker):

| Módulo | Tests |
| --- | ---: |
| techretail-gateway | 27 |
| techretail-autenticacion | 26 |
| techretail-producto | 40 |
| techretail-monitoreo | 25 |
| techretail-cliente | 6 |
| techretail-pedido | 6 |
| techretail-pago | 7 |
| techretail-inventario | 7 |
| techretail-notificacion | 6 |
| techretail-facturacion-sunat | 7 |
| **Total** | **157** |

- Nuevos: 30 pruebas (4–5 de seguridad por módulo nuevo, 2 de validación de nulos, 1 del handler 409).
- Ajuste de tests: `management.health.rabbit.enabled=false` en pedido/inventario/notificación porque no hay broker en la suite; en producción el health de Rabbit sigue activo.
- Pendiente inmediato: ejecutar `.\scripts\test-all.ps1` como gate maestro y luego el informe final de P1.

### L4 — Gate maestro y cierre de P1

- `.\scripts\test-all.ps1` ejecutado desde la raíz: **10/10 módulos OK, exit 0**.
- Surefire consolidado: **157 tests, 0 fallos, 0 errores, 0 omitidos**.
- `logs/` no se creó durante la suite: el perfil `test` usa solo consola.
- El spike temporal de OpenFeign se eliminó; no quedó ningún archivo de spike.
- Sin commits: todos los cambios quedan en el working tree para revisión humana.

Riesgos/observaciones para P2–P7:

1. `UserDetailsServiceAutoConfiguration` sigue generando un usuario en memoria y una contraseña aleatoria en el arranque (comportamiento preexistente en auth/producto, ahora visible también en los módulos nuevos). HTTP Basic y form login están deshabilitados y la cadena es stateless, así que no es una vía de acceso; conviene excluir esa auto-configuración en P7 como higiene.
2. `facturacion-sunat` exige ADMIN/EMPLEADO en `/ws/**`, igual que el gateway. La llamada interna de Pedido en P5 deberá usar `X-Service-Key` (D3) o un mecanismo equivalente; un token CLIENTE no alcanza.
3. OpenFeign quedó verificado a nivel de contexto y compilación, no con llamadas HTTP reales; P4 debe cubrirlo con mocks/stubs y pruebas de contrato.
4. Los endpoints de springdoc en los módulos nuevos quedan autenticados por `anyRequest().authenticated()`; si el curso exige Swagger público, se decide en P6.
5. La suite no levanta PostgreSQL ni RabbitMQ: los health de Rabbit se desactivan solo en `test`; en ejecución real siguen activos.

### L5 — Pedido P2 (verbatim)

Hola. Vamos a cerrar los commits de la Fase P1 e implementar la Fase P2 (ClienteService e InventarioService) del proyecto TechRetail SOA.

OBJETIVO CLARO
Consolidar la Fase P1 en commits lógicos separados y ejecutar la Fase P2 completa: habilitar el soporte de idCliente en JWT y gestión mínima de roles (D5/D13), e implementar de punta a punta techretail-cliente y techretail-inventario con sus endpoints públicos, internos (/internal/**), reglas de seguridad y pruebas sin Docker.

CONTEXTO Y AVANCES PREVIOS

Proyecto y Stack: TechRetail SOA (Spring Boot 4.1.1, Java 21, Spring Cloud OpenFeign 5.0.3, PostgreSQL en puerto 5433, Flyway, OpenTelemetry/Jaeger).

Estado actual: Fase P1 completada y verificada con .\scripts\test-all.ps1 (10/10 módulos en verde, 157 tests sin Docker), árbol de trabajo con cambios sin commitear y odd/tasks/proyecto-final.md creado.

Indicaciones o restricciones clave: La suite completa debe seguir corriendo 100% sin Docker (H2 compatible con PostgreSQL, auto-startup=false para RabbitMQ en tests). No hagas commits de P2 automáticamente; detente tras validar P2 para revisión.

RESPUESTAS Y DECISIONES TÉCNICAS

[Commits de P1]: Aprobado el trabajo de P1. Separa el commit en las unidades lógicas que propusiste (fundaciones/seguridad, contratos/logback, fix ZAP, script/seguimiento) usando Conventional Commits y verifica git status limpio antes de tocar código de P2.

[Observaciones de P1]: Aprobadas tus 5 observaciones. Dejamos la exclusión de UserDetailsServiceAutoConfiguration para P7, la visibilidad de Swagger/Springdoc para P6, y mantenemos el uso de X-Service-Key para llamadas internas en P5.

[Soporte D5 y D13]: Antes de cerrar techretail-cliente, verifica e implementa en techretail-autenticacion (y ruta correspondiente en techretail-gateway si falta) el campo nullable id_cliente en usuarios + claim idCliente en el JWT (D5), y los endpoints mínimos GET /api/usuarios y PUT /api/usuarios/{id}/rol bajo rol ADMIN (D13).

[Atomicidad de Inventario]: Usa una estrategia atómica de reserva de stock (update condicional o bloqueo pesimista) que funcione de forma consistente tanto en H2 (tests) como en PostgreSQL (producción). Deja preparada la interfaz/punto de publicación para stock.bajo (mockeable en tests) para conectarla al backbone RabbitMQ en P4.

INSTRUCCIONES Y REGLAS DE EJECUCIÓN

Revisa docs/contratos/contratos-p1.md, las migraciones V1 existentes y la configuración actual de autenticacion, cliente e inventario antes de proponer o escribir código.

Paso 1: Ejecuta los commits lógicos de P1 y confírmame los hashes generados.

Paso 2: Implementa el ajuste D5/D13 en techretail-autenticacion (y propagación del claim idCliente en JwtClaims donde corresponda) con sus pruebas.

Paso 3: Implementa techretail-cliente completo (entidad, repositorio, servicio, controller, DTOs, validaciones, 409 por duplicados, baja lógica INACTIVO, ownership de CLIENTE por idCliente, endpoints POST/GET/PUT y tests de controller, persistencia, seguridad y error dispatch).

Paso 4: Implementa techretail-inventario completo (entidades Inventario, Reserva, Alerta; endpoints públicos y /internal/inventario/** protegidos con X-Service-Key; operaciones de alta, consulta, reserva atómica, liberación, confirmación y alertas de stock bajo; tests de stock insuficiente 409 STOCK_INSUFICIENTE, liberación, alertas, concurrencia y seguridad).

Actualiza el progreso en odd/tasks/proyecto-final.md al cerrar P2.

Al finalizar P2, ejecuta .\scripts\test-all.ps1 para confirmar que los 10 módulos pasan en verde sin Docker y detente sin hacer commits de P2, mostrándome el resumen de cambios, hashes de P1, conteo actualizado de tests y cualquier bloqueo o riesgo detectado.

Por favor, confirma que leíste la estructura y el contexto, y dame un resumen breve del plan de trabajo antes de empezar.

### L6 — Decisión de contrato y ejecución de P1

- Contrato P1 vs V1/Avance2: Cliente usa `nombres`, `tipoDocumento`, `numeroDocumento` y `ciudad`; Inventario usa `idTienda`. El usuario eligió alinear P2 con la V1 y el Avance2, actualizar `contratos-p1.md` a v2 y mantener la V1.
- P1 commiteada en `feature/proyecto-final`: `e498777` (seguridad/fundaciones), `1d93eaf` (contratos/logback), `e4bbee3` (fix ZAP), `3e9aec9` (script/seguimiento). `git status` limpio antes de P2.

### L7 — Ejecución de P2

Implementado (sin commits, todo en el working tree):

- **D5 — `idCliente`.** `V2__add_id_cliente_to_usuarios.sql` agrega `usuarios.id_cliente` nullable; `Usuario.idCliente`; `JwtClaims.ID_CLIENTE`; `JwtService.emitir(...)` recibe `idCliente` y solo agrega el claim cuando no es null; `TokenValidado` lo expone y `AuthService.autenticar` lo propaga. En P2 no hay endpoint público que asigne `idCliente`: los tests lo fijan por repositorio.
- **D13 — usuarios/roles.** `UsuarioResponse`, `CambioRolRequest`, `UsuarioNoEncontradoException`, `UsuarioService`, `UsuarioController` con `@PreAuthorize("hasRole('ADMIN')")`; `ApiExceptionHandler` mapea 404. Se detectó que autenticación no validaba el JWT por sí misma (no tenía filtro): se agregó `JwtAuthenticationFilter` registrado con `addFilterAfter(..., SecurityContextHolderFilter.class)`; sin él `/api/usuarios/**` respondía 401 siempre. Gateway: ruta `[11]` `/api/usuarios/**` → `SERVICIO_AUTENTICACION_URL:8088` y regla `hasRole(admin)`.
- **Cliente (contrato V1/Avance2).** `Cliente`, `ClienteRepository`, `ClienteRequest`, `ClienteResponse`, `ClienteService`, `ClienteController`, `ClienteInternoController`, excepciones y `ApiExceptionHandler`. Duplicados de `email`/`numeroDocumento` → 409; `estado=INACTIVO` como baja lógica. Ownership: `JwtService` extendido con `idCliente`, `JwtAuthenticationFilter` expone `ATRIBUTO_ID_CLIENTE`, `GET /api/clientes/{id}` compara el claim para CLIENTE (sin claim o distinto → 403). `@Pattern` con `(?i)` para aceptar minúsculas en `tipoDocumento`/`estado`.
- **Cliente (interno).** `ServiceKeyFilter` con comparación `MessageDigest.isEqual` sobre `techretail.internal.service-key`; `/internal/**` permitAll + filtro; `GET /internal/clientes/{id}`; el gateway no enruta `/internal/**`. `ApiErrorWriter` pasó a público para reutilizarlo.
- **Inventario.** `V2__add_stock_reservado_and_reserva_cabecera.sql`: `stock_reservado`, `reservas_cabecera`, `reservas.id_reserva`, índices. Entidades `Inventario`, `ReservaCabecera`, `Reserva`, `Alerta`; repositorios con updates condicionales `reservar`, `liberar`, `confirmar`, `ajustar` (`clearAutomatically = true`). `InventarioService` con reserva atómica multi-ítem (rollback completo si un ítem no alcanza), confirmar/liberar idempotentes, 409 en transición inválida, alerta `PENDIENTE` sin duplicados y publicación vía `StockBajoPublisher` (`NoOpStockBajoPublisher` por defecto, mockeable). Controllers públicos (`POST/GET/PUT /api/inventario`, `GET /api/inventario/alertas`) e internos (`POST /internal/inventario/reservas`, `.../confirmar`, `.../liberar`) con `X-Service-Key`. Modelo de stock: `stock` físico, `stockReservado` acumulado, `stockDisponible = stock - stockReservado`; la reserva no descuenta `stock`.
- **Contratos v2.** `docs/contratos/contratos-p1.md` alineado a V1/Avance2 (Cliente e Inventario), sección Usuarios/roles D13, JWT `idCliente` opcional, sobre de error real sin `timestamp`, reserva atómica y `stock.bajo`.

Verificación por módulo (sin Docker):

| Módulo | P1 | P2 |
| --- | ---: | ---: |
| techretail-gateway | 27 | 27 |
| techretail-autenticacion | 26 | 40 |
| techretail-producto | 40 | 40 |
| techretail-monitoreo | 25 | 25 |
| techretail-cliente | 6 | 27 |
| techretail-pedido | 6 | 6 |
| techretail-pago | 7 | 7 |
| techretail-inventario | 7 | 27 |
| techretail-notificacion | 6 | 6 |
| techretail-facturacion-sunat | 7 | 7 |
| **Total** | **157** | **212** |

- Nuevas pruebas: 55 (autenticación +14: 11 de D13 + 3 de JWT/`idCliente`; cliente +21: 18 de controller/contrato + 3 de persistencia; inventario +20 de controller, reserva, liberación, alertas y concurrencia real por el último ítem de stock).
- `.\scripts\test-all.ps1` ejecutado desde la raíz: **10/10 módulos OK, exit 0**; surefire consolidado **212 tests, 0 fallos, 0 errores, 0 omitidos**.
- `git status` con todos los cambios de P2 sin stage; no se hizo ningún commit de P2.

Riesgos/observaciones para P3–P7:

1. `reservas.id_reserva` queda nullable para no romper datos previos; la respuesta usa el id de `reservas_cabecera`. Si P3 exige `NOT NULL`, hay que migrar con backfill.
2. La alerta se evalúa después del update condicional; con dos reservas concurrentes que dejan el stock justo en el mínimo puede persistirse una sola alerta (la restricción de "sin duplicar PENDIENTE" se cumple), pero el evento `stock.bajo` podría no emitirse una segunda vez. Aceptable hasta conectar RabbitMQ en P4.
3. `NoOpStockBajoPublisher` no publica nada todavía: P4 debe reemplazarlo por el publisher AMQP y cubrirlo con tests de evento.
4. El ownership de CLIENTE en cliente compara el claim `idCliente`; un token emitido antes de D5 (sin claim) recibe 403, no 401. Es el comportamiento especificado en S14.
5. La suite sigue sin Docker: H2 modo PostgreSQL y sin listeners de RabbitMQ. La concurrencia se prueba con hilos dentro de la misma transacción H2; PostgreSQL real queda para la prueba manual de P3/P7.
6. Las 5 observaciones de P1 siguen vigentes (exclusión de `UserDetailsServiceAutoConfiguration` en P7, springdoc autenticado a decidir en P6, `X-Service-Key` para llamadas internas, etc.).

### L8 — Ejecución de P3 (pago y facturación SOAP)

**P2 cerrado primero.** Los cambios de P2 se consolidaron en 4 commits sobre `feature/proyecto-final` y el árbol quedó limpio antes de tocar P3:

| Commit | Contenido |
| --- | --- |
| `1379059` | `feat(autenticacion)`: D5 (`idCliente`) + D13 (`/api/usuarios`) + ruta/regla del gateway |
| `e8fd6eb` | `feat(cliente)`: CRUD con propiedad por `idCliente` y `/internal/clientes/{id}` |
| `9e5c5c9` | `feat(inventario)`: stock, reserva atómica, confirmar/liberar y alertas |
| `da069f3` | `docs(contracts)`: contratos v2 + este documento |

**Spike previo (sin bloqueo).** `.\mvnw.cmd -o generate-sources` con jaxb2-maven-plugin 3.1.0 genera `com.techretail.facturacion.{FacturaRequest,FacturaResponse,ObjectFactory}`; `idPedido` sale como `Long` (nullable) y `monto` como `BigDecimal`. Spring-WS 5.0.2 + `spring-ws-test` 5.0.2 y `@EnableWs` levantan en Boot 4.1.1.

**Hallazgo del spike que sí obligó un cambio:** Spring-WS 5 ya no arrastra `wsdl4j`, así que `DefaultWsdl11Definition` falla con `NoClassDefFoundError: javax/wsdl/extensions/ExtensibilityElement`. Se agregó `wsdl4j:wsdl4j:1.6.3` explícito al pom de facturación (solo lo necesita la generación del WSDL; el endpoint SOAP funciona sin él).

**Pago implementado.**

- `V2__add_id_cliente_and_idempotencia.sql`: `id_cliente`, `ultimos4`, `clave_idempotencia` + índice único, índices por pedido y cliente. `numero_tarjeta` y `titular` de la V1 **nunca se escriben**.
- `Pago`, `PagoRepository`, `PagoRequest`/`PagoResponse`, `TarjetaSimulador`, `PagoService`, `PagoController`, `PagoInternoController`, excepciones y `ApiExceptionHandler`.
- Idempotencia: `Idempotency-Key` o `PEDIDO-<idPedido>`; mismo pedido+monto → `200` con el pago existente; distinto → `409`; un pedido no acumula dos `APROBADO`; un `RECHAZADO` permite reintento con otra clave.
- `Pago.fecha` se trunca a segundos para que el replay devuelva exactamente el mismo JSON (la base redondeaba la precisión de nanos).
- Seguridad: `ADMIN`/`CLIENTE` en `/api/pagos/**`; `CLIENTE` sin claim `idCliente` → `403`; dueño o `ADMIN` para leer; `/internal/pagos/**` con `X-Service-Key`. `JwtClaims`/`JwtService`/`JwtAuthenticationFilter` extendidos con `idCliente`.
- `PagoAprobadoPublisher` + `NoOpPagoAprobadoPublisher`: `pago.aprobado` queda listo para RabbitMQ en P4.

**Facturación implementada.**

- `V2__add_id_pedido_to_facturas.sql`: `id_pedido` nullable + índice y índice único en `numero_factura`.
- `Factura`, `FacturaRepository`, `FacturaService` (validación, mock SUNAT, `F001-%08d` tras `saveAndFlush`), `FacturacionEndpoint`, `FacturaRequestInvalidaException`.
- `WebServiceConfig` con `@EnableWs`, `MessageDispatcherServlet` en `/ws/*`, `DefaultWsdl11Definition` llamado `facturacion` y `SimpleXsdSchema` sobre `wsdl/facturacion.xsd`.
- `FacturacionFaultResolver extends SoapFaultMappingExceptionResolver`: razón estable + `<fac:detalle>` con el campo inválido. El mapeo declarativo no admite texto dinámico y la interfaz `SoapFault` no expone `addFaultReasonText`.
- `WsdlQueryFilter`: Spring-WS resuelve el WSDL por sufijo `.wsdl`, así que un filtro reenvía `/ws/facturacion?wsdl` a `/ws/facturacion.wsdl` para que la URL documentada en el contrato funcione.
- `ServiceKeyFilter` dual: `/internal/**` exige la clave; en `/ws/**` una clave válida autentica como `ROLE_SERVICIO` y sin cabecera sigue el camino JWT. Se registra con `addFilterBefore(..., AuthorizationFilter.class)`; hubo que aceptar reemplazar la autenticación anónima, porque `AnonymousAuthenticationFilter` corre antes y dejaba `authentication != null`.

**Verificación por módulo (sin Docker):**

| Módulo | P2 | P3 |
| --- | ---: | ---: |
| techretail-gateway | 27 | 27 |
| techretail-autenticacion | 40 | 40 |
| techretail-producto | 40 | 40 |
| techretail-monitoreo | 25 | 25 |
| techretail-cliente | 27 | 27 |
| techretail-pedido | 6 | 6 |
| techretail-pago | 7 | **30** |
| techretail-inventario | 27 | 27 |
| techretail-notificacion | 6 | 6 |
| techretail-facturacion-sunat | 7 | **27** |
| **Total** | **212** | **255** |

- Nuevas pruebas: 43 (pago +23, facturación +20).
- `.\scripts\test-all.ps1` ejecutado desde la raíz: **10/10 módulos OK, exit 0**; surefire consolidado **255 tests, 0 fallos, 0 errores, 0 omitidos**.
- `git status` con todos los cambios de P3 sin stage; no se hizo ningún commit de P3.

**Riesgos/observaciones para P4–P7:**

1. **Contradicción de contrato resuelta a favor del documento.** La instrucción de la sesión decía "tarjeta terminada en `0000` → RECHAZADO", pero el contrato congelado (v2) y su propio ejemplo dicen `0000` → `APROBADO` y `0001` → `RECHAZADO`. Se implementó el contrato. Si se quiere invertir, hay que cambiar contrato y pruebas juntos.
2. `POST /internal/pagos` no existe todavía: P5 puede o reenviar el JWT del `CLIENTE` (la ruta pública ya lo admite) o agregar la variante interna con `X-Service-Key`. Las lecturas internas ya están.
3. `wsdl4j:1.6.3` es una dependencia nueva y **no** viene gestionada por el BOM de Boot 4: la versión está fijada a mano.
4. `GET /api/pagos/pedido/{idPedido}` devuelve una **lista** de intentos (puede haber un `RECHAZADO` y luego un `APROBADO`). El contrato solo definía `GET /api/pagos/{id}`.
5. La factura `RECHAZADA` también recibe `numeroFactura`; se conserva el intento. Si el negocio exige no numerar rechazos, es un cambio de una línea en `FacturaService`.
6. Dos contextos de prueba de facturación (MOCK para `MockWebServiceClient`, `RANDOM_PORT` para HTTP real) comparten la misma base H2; Flyway ve la historia ya aplicada en el segundo arranque.
7. Las observaciones de P1/P2 sobre `reservas.id_reserva` nullable y el publisher no-op de stock siguen vigentes para P4.

### L9 — Pedido P4 (verbatim)

Hola. Aprobamos la Fase P3 para commitear en bloques lógicos y avanzamos con la Fase P4 (NotificacionService y backbone de mensajería RabbitMQ) del proyecto TechRetail SOA.

OBJETIVO CLARO
Consolidar la Fase P3 en commits lógicos dentro de feature/proyecto-final e implementar de punta a punta la Fase P4: topología RabbitMQ (D8), productores AMQP reales en inventario, pago y pedido, y el consumidor + API REST de techretail-notificacion con idempotencia, manteniendo los 10 módulos en verde sin Docker.

CONTEXTO Y AVANCES PREVIOS

Proyecto y Stack: TechRetail SOA (Spring Boot 4.1.1, Java 21, PostgreSQL en puerto 5433, Flyway, RabbitMQ, Spring-WS, OpenTelemetry/Jaeger).

Estado actual: Rama feature/proyecto-final, P1 y P2 commiteadas (da069f3), P3 completa en working tree con 255 tests en verde (10/10 módulos sin Docker).

Indicaciones o restricciones clave: La suite completa (.\scripts\test-all.ps1) debe seguir pasando al 100% sin Docker (spring.rabbitmq.listener.simple.auto-startup=false en tests, health de Rabbit desactivado en perfil test, RabbitTemplate mockeado en tests de productores y pruebas directas de listeners sin broker). No hagas commits de P4 automáticamente; detente tras validar P4 para revisión.

RESPUESTAS Y DECISIONES TÉCNICAS

[Commits de P3]: Aprobado todo P3. Divídelo en commits lógicos en feature/proyecto-final usando Conventional Commits: (1) techretail-pago, (2) techretail-facturacion-sunat, y (3) documentación (docs/contratos/contratos-p1.md y odd/tasks/proyecto-final.md). Verifica git status limpio antes de tocar código de P4.

[Resolución de observaciones de P3]:

Obs 1 (0000 → APROBADO / 0001 → RECHAZADO): Aprobado mantener el contrato congelado v2.

Obs 2 (wsdl4j:1.6.3): Aprobado.

Obs 3 (POST /internal/pagos): Lo agregaremos en P5 para mantener D3 consistente desde Pedido.

Obs 4 (GET /api/pagos/pedido/{idPedido} devuelve lista) y Obs 5 (persistir intentos de factura RECHAZADA): Aprobados tal como están.

Obs 6: Reemplazamos los publishers NoOp de inventario y pago ahora en P4; reservas.id_reserva sigue nullable.

[Topología y formato de eventos (D8)]:

Exchange topic techretail.eventos (durable).

Colas durables: techretail.notificaciones (bindings pedido.confirmado, pago.aprobado) y techretail.alertas (binding stock.bajo).

Dead-letter exchange + DLQ techretail.dlq enlazadas a ambas colas.

Envelope JSON estándar (eventId, tipo, version, timestamp, payload), mensajes persistentes y serialización JSON explícita para evitar conflictos Jackson 2/3 en Spring Boot 4.1.1.

[Idempotencia en Notificación]: Agrega migración V2 en techretail-notificacion con evento_id único; si llega un evento ya procesado, ignóralo limpiamente (sin relanzar excepción hacia la DLQ).

INSTRUCCIONES Y REGLAS DE EJECUCIÓN

Revisa docs/contratos/contratos-p1.md, la migración V1 de notificacion, y los publishers NoOp de inventario y pago antes de escribir código.

Paso 1: Realiza los commits lógicos de P3 y repórtame los hashes generados.

Paso 2: Configura AMQP y productores reales con serialización JSON explícita en:

techretail-inventario: reemplaza NoOpStockBajoPublisher por implementación RabbitMQ (stock.bajo).

techretail-pago: agrega spring-boot-starter-amqp (asegurando management.health.rabbit.enabled=false en application-test.properties) y reemplaza NoOpPagoAprobadoPublisher por implementación RabbitMQ (pago.aprobado).

techretail-pedido: crea la configuración AMQP + PedidoConfirmadoPublisher (pedido.confirmado) listo para ser invocado desde la saga en P5.

Agrega tests unitarios verificando que cada productor publica al exchange, routing key y envelope JSON esperados usando RabbitTemplate mockeado.

Paso 3: Implementa techretail-notificacion completo: topología declarativa (exchange, colas, bindings y DLQ), migración V2 con evento_id único, entidad, repositorio, servicio, @RabbitListener para techretail.notificaciones y techretail.alertas con idempotencia, endpoints REST GET /api/notificaciones y GET /api/notificaciones/{id} con seguridad JWT alineada al contrato, y tests de listener (persistencia de los 3 eventos, duplicado ignorado por evento_id, payload inválido), controller y seguridad sin broker.

Paso 4: Actualiza odd/tasks/proyecto-final.md (y contratos-p1.md si requiere precisión), ejecuta .\scripts\test-all.ps1 confirmando 10/10 módulos en verde sin Docker, y detente sin commitear P4 entregándome los hashes de P3, resumen de cambios, conteo consolidado de tests y cualquier riesgo u observación.

Por favor, confirma que leíste la estructura y el contexto, y dame un resumen breve del plan de trabajo antes de empezar.

### L10 — Consolidación de P3 y ejecución/cierre de P4

**P3 consolidado en Git primero.** Antes de iniciar P4, el árbol de P3 quedó commiteado en 3 bloques lógicos sobre `feature/proyecto-final`:

| Commit | Contenido |
| --- | --- |
| `a6d41a7` | `feat(pago)`: simulador determinista con idempotencia, propiedad por `idCliente` y `/internal/pagos/**` |
| `19c303a` | `feat(facturacion)`: endpoint SOAP contract-first con mock SUNAT, WSDL y `ServiceKeyFilter` dual |
| `239c28d` | `docs(contracts)`: registro de entrega P3 en contratos y este documento |

**Productores AMQP implementados (S33, S35–S37).**

- **Sobre y serialización común.** `EventoEnvelope` (`{eventId, tipo, version=1, timestamp, payload}`) y `AmqpEventosConfig` con `TopicExchange("techretail.eventos", true, false)` + `JacksonJsonMessageConverter` (Jackson 3) y `DefaultJacksonJavaTypeMapper`. Mensajes publicados con `MessageDeliveryMode.PERSISTENT` y `content-type: application/json`.
- **Inventario (`stock.bajo`).** `RabbitStockBajoPublisher` reemplaza a `NoOpStockBajoPublisher` (eliminado); publica `{idProducto, idTienda, stockActual, stockMinimo}`.
- **Pago (`pago.aprobado`).** `techretail-pago` agrega `spring-boot-starter-amqp` y `spring-boot-starter-amqp-test`, desactiva `auto-startup` y `management.health.rabbit` en `application-test.properties`, y reemplaza `NoOpPagoAprobadoPublisher` por `RabbitPagoAprobadoPublisher` (`{idPago, idPedido, monto, referencia, idCliente}`). `PagoControllerTests` pasa a `@MockitoBean PagoAprobadoPublisher`.
- **Pedido (`pedido.confirmado`).** `PedidoConfirmadoPublisher` + `RabbitPedidoConfirmadoPublisher` (`{idPedido, idCliente, total, estado}`) listos para ser invocados desde la saga de P5.
- **Pruebas de productores.** Cada módulo incorpora 2 tests unitarios con `RabbitTemplate` mockeado y verificación del JSON real emitido por Jackson 3.

**Consumidor, DLQ/reintentos y API REST en `techretail-notificacion` (S34, S38–S41).**

- **Esquema e idempotencia.** `V2__add_evento_id_and_correlacion.sql` agrega `evento_id` (nullable con índice único `ux_notificaciones_evento_id`), `id_cliente` (+ índice) e `id_pedido`. `NotificacionService` ignora sin excepción cualquier `eventId` ya registrado; un sobre o payload inválido lanza `EventoInvalidoException`.
- **Topología, converter y DLQ efectiva.** `AmqpNotificacionConfig` declara `techretail.eventos`, `techretail.notificaciones` (`pedido.confirmado`, `pago.aprobado`), `techretail.alertas` (`stock.bajo`), `techretail.eventos.dlx` y `techretail.dlq`, además de `JacksonJsonMessageConverter` con `TypePrecedence.INFERRED` explícito (probado frente a un header `__TypeId__` externo de otro microservicio). En `application.properties` se fija `spring.rabbitmq.listener.simple.default-requeue-rejected=false` y reintentos acotados (`retry.enabled=true`, `retry.max-retries=2` —propiedad de Boot 4.1.1—, `initial-interval=1000ms`, `multiplier=2.0`, `max-interval=5000ms`) para evitar reencolado infinito y garantizar el envío a `techretail.dlq` en ejecución real.
- **API REST y seguridad.** `GET /api/notificaciones` y `GET /api/notificaciones/{id}` con soporte del claim `idCliente` en `JwtClaims`/`JwtService`/`JwtAuthenticationFilter`: `ADMIN`/`EMPLEADO` ven todo; `CLIENTE` solo sus notificaciones (`403` sin claim o de otro cliente; `404` inexistente; `401` sin token).
- **Contratos v3.** `docs/contratos/contratos-p1.md` actualizado a `v3` con el sobre de eventos RabbitMQ, topología DLX/DLQ y sección `Notificaciones`.

**Verificación por módulo (sin Docker):**

| Módulo | P3 | P4 |
| --- | ---: | ---: |
| techretail-gateway | 27 | 27 |
| techretail-autenticacion | 40 | 40 |
| techretail-producto | 40 | 40 |
| techretail-monitoreo | 25 | 25 |
| techretail-cliente | 27 | 27 |
| techretail-pedido | 6 | **8** |
| techretail-pago | 30 | **32** |
| techretail-inventario | 27 | **29** |
| techretail-notificacion | 6 | **31** |
| techretail-facturacion-sunat | 27 | 27 |
| **Total** | **255** | **286** |

- Nuevas pruebas en P4: **31** (inventario +2, pago +2, pedido +2, notificación +25: 11 de controller, 7 de listener/idempotencia, 5 de topología/converter con `__TypeId__` externo, +1 de propiedades DLQ/retry y ajustes de seguridad).

**Observaciones clave para P5 (saga de `techretail-pedido`):**

1. **Ruta interna de cobro (`POST /internal/pagos`).** Según lo acordado al cerrar P3 (Obs 3), `techretail-pago` aún solo tiene lecturas en `/internal/pagos/**`; en P5 hay que exponer `POST /internal/pagos` protegido con `X-Service-Key` (aceptando `idCliente` explícito en el cuerpo interno) para no reenviar el JWT del `CLIENTE` (D3).
2. **`idTienda` entre Pedido e Inventario.** `POST /internal/inventario/reservas` exige `idTienda` por ítem, mientras que el ejemplo de `POST /api/pedidos` en `contratos-p1.md` envía `{idProducto, cantidad}`. En P5 conviene permitir `idTienda` opcional por ítem con tienda por defecto `1` para mantener retrocompatibilidad con el contrato y soportar multi-tienda.
3. **Datos fiscales para Facturación SOAP (`FacturaRequest`).** `techretail-facturacion-sunat` exige un `ruc` de 11 dígitos. Como un cliente en `db_cliente` puede tener `DNI` (8 dígitos), `CE` o `RUC` (11 dígitos), Pedido deberá consultar `/internal/clientes/{id}` y aplicar una regla explícita (usar el `numeroDocumento` si es `RUC` de 11 dígitos, un `ruc` enviado opcionalmente en el pedido, o omitir/usar RUC genérico de boleta/prueba según se defina al abrir P5).
4. **Eventos adicionales reservados en el contrato.** `RabbitPedidoConfirmadoPublisher` ya está cableado para `pedido.confirmado`; si P5 emite también `pedido.creado`, `pedido.cancelado` o `factura.emitida` (D9), reutilizará el mismo `AmqpEventosConfig` y `EventoEnvelope`.
5. **Comportamiento de pausa de contexto en Spring Test (Boot 4).** Cuando Surefire alterna entre dos contextos `@SpringBootTest` cacheados en `techretail-notificacion`, el `stop()/start()` del caché intenta arrancar los contenedores `SimpleMessageListenerContainer` aunque `auto-startup=false`; sin broker registra un `Connection refused` puntual e inocuo y termina los 31 tests en verde.

### L11 — Ejecución y cierre de P5 (`POST /internal/pagos` y saga de `techretail-pedido`)

**P4 consolidado en Git primero.** Antes de arrancar P5, P4 quedó commiteado en 3 bloques lógicos sobre `feature/proyecto-final`: `893e515` (productores AMQP), `90664a1` (`techretail-notificacion` + DLQ/reintentos) y `a61f28e` (contratos v3 y este documento).

**Cobro interno en `techretail-pago` (`S43`).**

- `PagoInternoRequest` y `POST /internal/pagos` en `PagoInternoController`, protegidos por `ServiceKeyFilter` (`X-Service-Key`).
- Recibe `idCliente` opcional en el cuerpo y `Idempotency-Key` en cabecera, delegando en `PagoService.registrar(...)`: preserva la propiedad del recurso (`GET /api/pagos/**`), la correlación de `pago.aprobado`, el simulador determinista (`0000` → `APROBADO`, `0001` → `RECHAZADO`) y la no persistencia de PAN/CVV.
- 3 pruebas nuevas en `PagoControllerTests` (`32` → `35` tests en `techretail-pago`).

**Orquestación, esquema y saga en `techretail-pedido` (`S44`–`S50`).**

- **Esquema y persistencia.** `V2__expand_pedidos_for_saga.sql` amplía `estado` a `VARCHAR(30)` e importes a `NUMERIC(12,2)`, y añade `id_reserva`, `id_pago`, `referencia_pago`, `ultimos4_tarjeta`, `ruc_facturacion`, `numero_factura`, `clave_idempotencia` (índice único), `motivo_estado`, `fecha_actualizacion` e `id_tienda`/`nombre_producto` en `pedido_items`. `PedidoPersistenciaService` aisla cada hito en transacciones cortas para no retener conexiones JDBC durante llamadas HTTP/SOAP y garantizar que las compensaciones queden persistidas.
- **Clientes síncronos.** `FeignIntegracionConfig` + `ClienteFeignClient`, `InventarioFeignClient` y `PagoFeignClient` con `InternalServiceFeignConfig` (`X-Service-Key` + `FeignErrorDecoder`), y `ProductoFeignClient` con `PublicServiceFeignConfig` (sin credenciales). `HttpFacturacionSoapClient` invoca `POST /ws/facturacion` con `X-Service-Key`, timeouts acotados y parser DOM protegido contra XXE.
- **Saga en 1 paso y compensaciones (`PedidoService`).**
  - Cálculo D4 con IGV incluido: `total = Σ(precio × cantidad)`, `subtotal = total / 1.18` (`HALF_UP`), `igv = total - subtotal`; `idTienda` por defecto `1`.
  - Si falla reserva de stock (`409`), marca el intento `CANCELADO` y responde `409 STOCK_INSUFICIENTE` sin dejar reservas huérfanas.
  - Si el pago devuelve `RECHAZADO` o falla la comunicación, compensa liberando la reserva (`POST /internal/inventario/reservas/{id}/liberar`) y deja el pedido en `PAGO_RECHAZADO`.
  - Tras cobro `APROBADO`, confirma stock (`POST /internal/inventario/reservas/{id}/confirmar`) e invoca Facturación SOAP. Si falla SOAP o SUNAT rechaza el comprobante, conserva pago y stock confirmado y deja el pedido en `FACTURACION_PENDIENTE`.
  - En camino feliz (`EMITIDA`), guarda `numeroFactura`, marca `FACTURADO` y publica `pedido.confirmado` mediante `PedidoConfirmadoPublisher`.
- **Resolución de contradicción en el RUC genérico (`S48`).** La instrucción sugería `20000000001` para clientes `DNI`/`CE` con el objetivo explícito de que *"cualquier cliente demo complete la saga hasta la factura"*, pero el contrato congelado (`S29` / `FacturaService.mockSunat`) rechaza todo RUC terminado en `1` (`RECHAZADA`) y aprueba los terminados en `0` (`EMITIDA`). Siguiendo el precedente de P3 (`L8` Obs 1), se configuró `techretail.pedido.ruc-generico=${FACTURACION_RUC_GENERICO:20000000000}` (terminado en `0`) para que los clientes `DNI`/`CE` completen el flujo hasta `FACTURADO` en ejecución real, manteniendo `ruc` explícito o RUC terminado en `1` para provocar `RECHAZADA` → `FACTURACION_PENDIENTE`.
- **API REST, devolución y seguridad.** `JwtClaims`/`JwtService`/`JwtAuthenticationFilter` extendidos con `idCliente`; `SecurityConfig` restringe `PUT /api/pedidos/*/estado` a `ADMIN`/`EMPLEADO`; `POST /api/pedidos/{id}/devolucion` transiciona `FACTURADO` → `DEVUELTO` de forma controlada e idempotente.
- **Pruebas nuevas en `techretail-pedido`.** +18 pruebas (`8` → `26`): 3 de cliente SOAP + XXE (`HttpFacturacionSoapClientTests`), 2 de interceptor/decoder Feign (`FeignIntegracionTests`) y 13 escenarios integrales de saga, compensaciones, SQL directo, devolución y propiedad (`PedidoSagaControllerTests`).

**Verificación por módulo (sin Docker):**

| Módulo | P4 | P5 |
| --- | ---: | ---: |
| techretail-gateway | 27 | 27 |
| techretail-autenticacion | 40 | 40 |
| techretail-producto | 40 | 40 |
| techretail-monitoreo | 25 | 25 |
| techretail-cliente | 27 | 27 |
| techretail-pedido | 8 | **26** |
| techretail-pago | 32 | **35** |
| techretail-inventario | 29 | 29 |
| techretail-notificacion | 31 | 31 |
| techretail-facturacion-sunat | 27 | 27 |
| **Total** | **286** | **307** |

- Nuevas pruebas en P5: **21** (pago +3, pedido +18).
- Sin commits de P5: todos los cambios quedan en el working tree para revisión humana.

**Observaciones clave para P6 (Gateway: registro UDDI, fachada JSON↔XML y colección Postman):**

1. **RUC genérico `20000000000` vs `20000000001`.** Quedó configurado en `20000000000` (sobreescribible por `FACTURACION_RUC_GENERICO`) para respetar `S29` (`endsWith("1") → RECHAZADA`) y permitir que un cliente con `DNI` llegue a `FACTURADO` en pruebas E2E con Docker/Postman. Para demostrar rechazo SUNAT en Postman basta enviar `"ruc": "20000000001"` en `POST /api/pedidos`.
2. **Reglas del Gateway sobre `/api/pedidos/**`.** Actualmente el gateway exige solo `.authenticated()` en `/api/pedidos/**` y delega el control fino a `techretail-pedido` (`PUT /api/pedidos/*/estado` ya exige `ADMIN`/`EMPLEADO` en `techretail-pedido`). En P6 conviene reflejar también `PUT /api/pedidos/*/estado → ADMIN/EMPLEADO` en `SecurityConfig` del gateway para defensa en profundidad simétrica.
3. **Registro UDDI (`servicios_registro` en `db_esb`, D10).** El gateway usa `JdbcTemplate` (sin JPA ni R2DBC); el registro de servicios debe implementarse con `JdbcTemplate` + migración Flyway en `techretail-gateway` atendiendo localmente `/api/registro/servicios` (`GET` público, `POST`/`PUT` solo `ADMIN`).
4. **Fachada REST JSON ↔ SOAP XML en el Gateway (si aplica en P6).** `/ws/facturacion` ya está enrutado como SOAP puro para `ADMIN`/`EMPLEADO`; si en P6 se expone una fachada JSON en el gateway (p. ej. `POST /api/facturacion`), el gateway no debe reenviarla por el filtro proxy de `/ws/**` sino traducir internamente JSON ↔ sobre SOAP hacia `SERVICIO_FACTURACION_URL` reutilizando `ADMIN`/`EMPLEADO` o `X-Service-Key`.
5. **Visibilidad de Swagger / OpenAPI (`springdoc`).** Sigue pendiente decidir en P6 (Obs 4 de P1) si `/v3/api-docs` y `/swagger-ui/**` se abren públicamente o permanecen autenticados para la entrega final.

### L12 — Consolidación de P5 y ejecución/cierre de P6 (UDDI, fachada SOAP, hardening y Swagger)

**P5 consolidado en Git primero.** Antes de tocar P6, los cambios de P5 se commitearon en 3 bloques lógicos sobre `feature/proyecto-final` con árbol limpio:

| Commit | Contenido |
| --- | --- |
| `1c7fe5d` | `feat(pago)`: `POST /internal/pagos` con `idCliente` explícito e `Idempotency-Key` |
| `886a873` | `feat(pedido)`: migración `V2`, clientes OpenFeign/SOAP, saga con compensaciones y pruebas |
| `8ff7b22` | `docs(contracts)`: contratos v4 y cierre `L11` de P5 |

**Implementado en P6 (sin commits, todo en el working tree):**

- **Catálogo UDDI sobre `JdbcTemplate` (`D10`, `S52`, `S53`).**
  - `V2__expand_and_seed_servicios_registro.sql` alinea `servicios_registro` con el contrato (`descripcion`, `url`/`wsdl` ampliados, `estado` `VARCHAR(15)`) y siembra de forma determinista los 10 microservicios del ecosistema en estado `ACTIVO`.
  - `ServicioRegistroRepository`, `ServicioRegistroService`, `ServicioRegistroController` (`GET /api/registro/servicios`, `GET /api/registro/servicios/{nombre}`, `POST /api/registro/servicios`, `PUT /api/registro/servicios/{nombre}`) y `ServiceKeyFilter` dual (`ADMIN` o `X-Service-Key`). Validación estricta de URL `http`/`https` con host, `404` si no existe, `409` en duplicado y manejador acotado `ApiExceptionHandler` que no interfiere con el `/error` dispatch de `MonitoreoAuditoriaController`.
- **Fachada REST JSON ↔ SOAP XML en el Gateway (`D2`, `S54`).**
  - `FacturacionFacadeController` (`POST /api/facturacion/boletas`) y `FacturacionSoapFacadeClient` para `ADMIN`/`EMPLEADO`: valida JSON (`400`), construye sobre SOAP 1.1 hacia `SERVICIO_FACTURACION_URL/ws/facturacion` con `X-Service-Key`, parsea la respuesta con `DocumentBuilderFactory` blindado contra XXE y mapea `SOAP-ENV:Client` Fault a `400` y fallos downstream/XXE a `502`. `/ws/facturacion` y `/ws/facturacion.wsdl` continúan como pass-through SOAP directo.
  - `ServiceDestinationResolver` incorpora `/api/facturacion`, `/api/usuarios` y `/api/auditoria` para trazabilidad completa en `auditoria_logs`.
- **Hardening del ESB y apertura `GET` de Swagger (`S55`, `S56`).**
  - `SecurityConfig` del Gateway exige `ADMIN`/`EMPLEADO` también en `PUT /api/pedidos/*/estado` y `/ws/facturacion.wsdl`, y mantiene `/v3/api-docs` y `/swagger-ui` cerrados en `:8090`.
  - `LocationRewriteFilter` envuelve `HttpServletResponse` antes del commit para reescribir el origen interno del microservicio en la cabecera `Location` hacia el origen público del Gateway, preservando ruta, query y fragmento sin exponer `/internal/**`.
  - Los 6 servicios REST con `springdoc` (`cliente`, `producto`, `pedido`, `pago`, `inventario`, `notificacion`) habilitan acceso público únicamente por `GET` a `/v3/api-docs`, `/v3/api-docs/**`, `/swagger-ui/**` y `/swagger-ui.html`.
- **Contratos v5.** `docs/contratos/contratos-p1.md` actualizado con la fachada `POST /api/facturacion/boletas`, el contrato UDDI definitivo y la matriz de seguridad consolidada.

**Verificación por módulo (sin Docker):**

| Módulo | P5 | P6 |
| --- | ---: | ---: |
| techretail-gateway | 27 | **40** |
| techretail-autenticacion | 40 | 40 |
| techretail-producto | 40 | 40 |
| techretail-monitoreo | 25 | 25 |
| techretail-cliente | 27 | 27 |
| techretail-pedido | 26 | **27** |
| techretail-pago | 35 | 35 |
| techretail-inventario | 29 | 29 |
| techretail-notificacion | 31 | 31 |
| techretail-facturacion-sunat | 27 | 27 |
| **Total** | **307** | **321** |

- Nuevas pruebas en P6: **14** (gateway +13: 5 de UDDI, 5 de fachada SOAP y 3 de reescritura de `Location` / hardening; pedido +1 de `GET` público vs `POST` bloqueado en `/v3/api-docs`).

**Pendientes exactos para P7 (cierre y validación con infraestructura):**

1. **Consolidación Git de P6:** crear los commits lógicos de P6 una vez revisado este corte.
2. **Higiene transversal menor (Obs 1 de P1):** excluir `UserDetailsServiceAutoConfiguration` en los módulos stateless para suprimir el password generado en consola al arrancar.
3. **Pruebas E2E con Docker real:** levantar `postgres`, `rabbitmq` y `jaeger`, verificar que `techretail-monitoreo` sondee en `UP` los servicios, ejecutar el flujo completo de compra por el Gateway (`:8090` → Auth → Cliente → Producto → Inventario → Pedido → Pago → Facturación SOAP → evento RabbitMQ → Notificación + Auditoría + UDDI + fachada `/api/facturacion/boletas`) y verificar trazas distribuidas en Jaeger (`:16686`).
4. **Colección Postman final y artefactos WSDL/XSD (`docs/`):** publicar la colección Postman ejecutable con variables/tests automatizados para todos los roles y flujos (feliz, compensaciones, UDDI, fachada SOAP, auditoría y monitoreo) y verificar copia actualizada de `docs/wsdl`.
5. **Reescaneo OWASP ZAP y checklist final de entrega:** correr ZAP contra el Gateway `:8090` confirmando 0 alertas altas/medios (`CORP`, `Location` reescrita, `400`/`409` sin fugas, Swagger no expuesto en el borde) y cerrar el documento final del proyecto.

### L13 — Consolidación de P6 y ejecución/cierre de P7A (entregables sin Docker)

**P6 consolidado en Git primero.** Los cambios de P6 se separaron en 3 commits lógicos sobre `feature/proyecto-final`:

| Commit | Contenido |
| --- | --- |
| `3021b39` | `feat(gateway)`: registro UDDI sobre `JdbcTemplate`, fachada `POST /api/facturacion/boletas` y `LocationRewriteFilter` |
| `56b6870` | `feat(seguridad)`: apertura pública `GET` de Swagger y OpenAPI en los 6 servicios REST con `springdoc` |
| `111f66f` | `docs(contracts)`: contratos v5 y cierre `L12` de P6 |

**Entregables y ajustes completados en P7A (en working tree, sin commits):**

- **Higiene de auto-configuración (`S59`).** Las 10 clases `*Application` excluyen `org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration` (paquete modular de Spring Boot 4.1.1), suprimiendo la generación innecesaria de credenciales en memoria en consola sin alterar la matriz JWT/CORP/401/403.
- **Scripts de orquestación local (`S60`).** `scripts/start-all.ps1` y `scripts/stop-all.ps1` con heap configurable (`-Xmx224m`, `-XX:MaxMetaspaceSize=192m`), `-Build` o empaquetado automático si falta el `.jar`, `-StartInfra`/`-StopInfra` con `Push-Location` a la raíz, orden de arranque que inicia `techretail-gateway` antes de `techretail-monitoreo` (evitando falsos `DOWN` en el primer sondeo), verificación de `ProcessName -like 'java*'` sobre `logs/run/*.pid`, sondeo de `/actuator/health` en `8081`–`8090` y parada limpia de árbol de procesos (`taskkill /T /F`).
- **Colección Postman final (`S61`).** `docs/postman_collection/techretail-final.json` (v2.1.0, 13 carpetas `00`–`12`, 91 requests y 39 variables encadenadas) cubriendo los 10 servicios, los 3 roles + sin token, saga completa como `ADMIN` con `idCliente` explícito (camino feliz + espera de notificación RabbitMQ, `409 STOCK_INSUFICIENTE`, `PAGO_RECHAZADO`, `FACTURACION_PENDIENTE`, `DEVUELTO`), propiedad/403 de `CLIENTE` (con nota SQL opcional para vincular `cliente@techretail.pe`), fachada `/api/facturacion/boletas`, SOAP `/ws/facturacion`, UDDI, monitoreo, auditoría y hardening. `techretail-avance3.json` y `techretail-completa.json` permanecen intactos.
- **OpenAPI del borde para ZAP (`S62`).** `docs/zap/openapi-gateway.yaml` (OpenAPI 3.0.3 v2.0.0, 28 rutas / 40 operaciones) alineado con `EstadoPedido` y `canal=EVENTO`, validado sin errores con `@redocly/cli`.
- **Contrato WSDL capturado (`S63`).** `docs/wsdl/facturacion.wsdl` generado desde el endpoint real en perfil `test` con `soap:address` apuntando a `http://localhost:8087/ws/facturacion` y `facturacion.xsd` normalizado en UTF-8 sin mojibake (sin dejar ningún test temporal).
- **Diagramas de arquitectura y procesos (`S64`).** 5 diagramas nuevos (`proceso-compra`, `proceso-devolucion` con rama `409` terminal corregida, `proceso-stock-bajo`, `as-is-vs-to-be`, `secuencia-esb-completa`) + actualización de `orquestacion-componentes` (`pago.aprobado`, `/api/usuarios/**`, DLQ y distinción Feign público vs `X-Service-Key`), todos renderizados a PNG de alta resolución con `@mermaid-js/mermaid-cli`.
- **Gate maestro sin Docker (`S65`).** `.\scripts\test-all.ps1` ejecutado sobre los 10 módulos: **10/10 OK, 321 tests, 0 fallos, 0 errores, 0 omitidos**. Sin commits de P7A; listo para revisión e inicio de P7B con Docker.

### L14 — Validación en vivo con Docker (Newman, Jaeger, OWASP ZAP) y cierre final P7B

**P7A consolidada en 3 commits lógicos sobre `feature/proyecto-final`:**

| Commit | Contenido |
| --- | --- |
| `3aec3e3` | `chore(seguridad): exclude UserDetailsServiceAutoConfiguration and normalize XSD` |
| `4f06adf` | `feat(ops): add startup scripts, final Postman collection, OpenAPI and WSDL` (con las 179 aserciones `pm.test(...)`) |
| `51745ad` | `docs(diagramas): add SOA process diagrams and record P7A delivery` |

**Resultados verificados en la corrida en vivo de P7B (10 microservicios + PostgreSQL + RabbitMQ + Jaeger):**

1. **Suite unitaria/integración sin Docker (`.\scripts\test-all.ps1`):** **10/10 módulos OK**, **321 tests** (`0` fallos, `0` errores, `0` omitidos).
2. **Suite E2E Newman (`docs/postman_collection/techretail-final.json`):** `1` iteración (`0` fallos), **92 peticiones HTTP** (`91` ítems + `1` sub-petición de sondeo asíncrono, `0` fallos), `91` test-scripts (`0` fallos), `8` prerequest-scripts (`0` fallos), **179 aserciones (`0` fallos)** en `28.8 s` (tiempo medio `79 ms`, mín `3 ms`, máx `1619 ms`, datos recibidos `479.37 kB`).
3. **Trazabilidad distribuida OpenTelemetry (`GET http://localhost:16686/api/services`):** **`total: 10` servicios** registrando spans correlacionados en Jaeger.
4. **Auditoría DAST OWASP ZAP 2.17.0 (`.\docs\zap\run-zap-scan.ps1` contra `:8090`):**
   - `44` URLs importadas desde `openapi-gateway.yaml` v2.0.0 y **`133` URLs totales** analizadas (`219` endpoints evaluados).
   - Resumen CLI: **`PASS: 120 | FAIL-NEW: 0 | FAIL-INPROG: 0 | WARN-NEW: 0 | WARN-INPROG: 0 | INFO: 0 | IGNORE: 0`** (`exit code 0`).
   - Resumen del reporte (`docs/zap/reports/zap-report.{html,md,json,pdf}`): **`0 High`, `0 Medium`, `0 Low`, `3 Informational`** (`100000` respuestas `4xx` esperadas ante fuzzing, `10049` contenido no cacheable por `Cache-Control: no-store` intencional de Spring Security y `90030` detección del WSDL autenticado `/ws/facturacion.wsdl`). El 100 % de las alertas `Low` del Avance 3 (`500` por duplicados/bytes nulos en Producto y ausencia de `Cross-Origin-Resource-Policy`) quedó erradicado.

**Entregables finales generados y sincronizados en P7B:**

- `docs/Informe_Final_TechRetail_SOA.md` — Informe académico completo de Semana 18 (10 secciones, diagramas embebidos con rutas relativas `diagramas/*.png`, comparativa ZAP y matriz del sílabo).
- `docs/presentacion_final.md` — Presentación ejecutiva Marp `16:9` de 14 diapositivas lista para exportar a PDF/PPTX.
- `README.md` — Documentación raíz actualizada al estado final de los 10 servicios implementados, variables de entorno completas, scripts `start-all`/`stop-all`/`test-all` y comandos de validación E2E.
- Archivos históricos de Avance 3 (`Avance3_TechRetail_SOA.md`, `presentacion_avance3.md`, `techretail-avance3.json`, `techretail-completa.json`) conservados intactos; servicios Java y contenedores Docker detenidos limpiamente (`stop-all.ps1 -StopInfra`).
