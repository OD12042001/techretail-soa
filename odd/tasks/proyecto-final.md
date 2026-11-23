# TechRetail SOA — Proyecto final (P1–P7)

Objetivo: cerrar el proyecto final de Arquitectura Orientada al Servicio sobre los 10 módulos independientes de TechRetail, manteniendo la suite 100 % ejecutable sin Docker y sin romper lo ya entregado en los Avances 1–3.

- Rama de trabajo: `feature/proyecto-final` (creada con los cuatro commits de P1).
- Estrategia de entrega: fases P1 → P7, con commits por unidad de trabajo y PR encadenados si el diff supera ~400 líneas.
- Runner único: `.\scripts\test-all.ps1` (Maven Wrapper por módulo, perfil `test`, H2 en memoria, sin Docker).
- Regla de esta sesión: P1 ya está commiteada; ejecutar P2 completo, actualizar este documento y detenerse sin commits de P2 para revisión humana.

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
| T23 | Pago: V2 (`id_cliente`, `ultimos4`, `clave_idempotencia`), entidad y repositorio | S24, S25 | inline | completada (sin commit) |
| T24 | Pago: DTOs, `TarjetaSimulador`, servicio con idempotencia y propiedad | S23, S25, S26 | inline | completada (sin commit) |
| T25 | Pago: controllers públicos e internos, `ApiExceptionHandler`, `ServiceKeyFilter` | S26, S27 | inline | completada (sin commit) |
| T26 | Pago: `PagoAprobadoPublisher` + NoOp y claim `idCliente` en su JWT | S27 | inline | completada (sin commit) |
| T27 | Pago: 23 pruebas de contrato, idempotencia, persistencia y seguridad | S23–S27 | inline | completada (sin commit) |
| T28 | Facturación: V2 `id_pedido`, entidad `Factura` y repositorio | S29 | inline | completada (sin commit) |
| T29 | Facturación: `WebServiceConfig`, `@EnableWs`, WSDL y `WsdlQueryFilter` | S28 | inline | completada (sin commit) |
| T30 | Facturación: `FacturaService`, endpoint SOAP y resolución de SOAP Fault | S29, S30 | inline | completada (sin commit) |
| T31 | Facturación: `ServiceKeyFilter` dual y reglas de `/ws/**` | S31 | inline | completada (sin commit) |
| T32 | Facturación: 10 pruebas de endpoint + 10 de seguridad/WSDL | S28–S31 | inline | completada (sin commit) |
| T33 | Actualizar contratos y este documento; `test-all.ps1` y reporte | S32 | inline | completada (sin commit) |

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
