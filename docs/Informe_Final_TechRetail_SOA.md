# PROYECTO FINAL
## ARQUITECTURA ORIENTADA A SERVICIOS (100000SI84)
### Entrega Final (Semana 18) — Implementación Integral, Validación E2E y Endurecimiento

**Nombre del proyecto:** Implementación de una Arquitectura SOA para TechRetail S.A.

**Curso:** Arquitectura Orientada al Servicio (100000SI84)
**Ciclo:** 2026 — Ciclo 2 Agosto
**Carrera:** Ingeniería de Sistemas e Informática
**Docente:** Calderón Chuquillanqui, Anthony Vidal
**Equipo:** Grupo 1
**Integrante:** [COMPLETAR: Apellidos, Nombres]
**Fecha de entrega:** 25 de noviembre de 2026

---

## 1. Resumen Ejecutivo y Decisiones Arquitectónicas

El presente informe documenta el cierre integral de la plataforma **TechRetail SOA**, diseñada para transformar la operación fragmentada de comercio electrónico y tiendas físicas de **TechRetail S.A.** en un ecosistema desacoplado, seguro, auditable y observable de **diez módulos autónomos** sobre **Java 21** y **Spring Boot 4.1.1** (**9 servicios de dominio/soporte + 1 Enterprise Service Bus / API Gateway**).

Al cierre de la Semana 18, el sistema opera al **100 % en producción local y en pruebas aisladas**:

- **10 proyectos Maven independientes** sin librería compartida ni reactor padre, cada uno con su propia base de datos PostgreSQL (*Database per Service*) gobernada por **Flyway** (`ddl-auto=validate`).
- **Interoperabilidad heterogénea real:** coexistencia de servicios **REST/JSON**, un servicio **SOAP 1.1 Contract-First** (`techretail-facturacion-sunat` con XSD/WSDL y JAXB 3.1.0), una **fachada mediadora JSON ↔ XML** en el ESB (`POST /api/facturacion/boletas`), un **catálogo UDDI** (`publish / find / bind` en `db_esb.servicios_registro`) y **mensajería asíncrona RabbitMQ** con *Dead-Letter Queue* (`techretail.dlq`) e idempotencia.
- **Orquestación de procesos con Saga y compensaciones:** `techretail-pedido` coordina de extremo a extremo la compra con cálculo oficial de precios con IGV incluido, reservas atómicas de stock, cobro idempotente sin persistir PAN/CVV, facturación electrónica y compensaciones automáticas ante fallos parciales.
- **Calidad y seguridad verificadas empíricamente:**
  - **321 pruebas automatizadas** en verde (`10/10` módulos sin requerir Docker, sobre H2 en modo PostgreSQL).
  - **92 peticiones HTTP y 179 aserciones E2E** ejecutadas con **Newman** contra el ecosistema vivo en Docker (`0` fallos, tiempo medio `79 ms`).
  - **10/10 servicios** exportando trazas distribuidas OpenTelemetry hacia **Jaeger**.
  - **0 alertas High, 0 Medium y 0 Low** (`120 PASS`, `exit code 0` sobre `133` URLs) en el reescaneo activo de **OWASP ZAP 2.17.0**, eliminando la totalidad de hallazgos pendientes del Avance 3.

### 1.1 Tabla de decisiones arquitectónicas congeladas (D1–D14)

| ID | Decisión aprobada | Materialización en el código |
|---|---|---|
| **D1** | Mantener **Spring Boot 4.1.1 / Java 21** y **10 módulos Maven independientes** sin librería común | Aislamiento estricto SOA; cada módulo compila, migra y despliega su propio `.jar` con su `mvnw`. |
| **D2** | `techretail-pedido` orquesta el proceso de compra; el Gateway enruta, media protocolos, autentica y audita | `PedidoService` orquesta vía OpenFeign y SOAP; `techretail-gateway` media `POST /api/facturacion/boletas` (JSON↔SOAP) y audita en `db_esb`. |
| **D3** | Llamadas internas servicio-a-servicio bajo `/internal/**` autenticadas con `X-Service-Key` | `ServiceKeyFilter` con comparación en tiempo constante (`MessageDigest.isEqual`); el Gateway jamás enruta `/internal/**`. |
| **D4** | Cálculo de importes en el servidor con precios vigentes de Producto e **IGV (18 %) incluido** | `total = Σ(precio × cantidad)`, `subtotal = total / 1.18` (`HALF_UP`), `igv = total - subtotal`. El cliente nunca envía precios. |
| **D5** | Propiedad de recursos (*ownership*) mediante claim opcional `idCliente` en el JWT | `CLIENTE` solo consulta/opera sus propios datos, pedidos, pagos y notificaciones (`403` ante acceso cruzado o falta de claim). |
| **D6** | Simulador de pago determinista e idempotente **sin persistir PAN ni CVV** | Solo se almacena `ultimos4` y `referencia` (`PAGO-###`); columnas heredadas sensibles permanecen `NULL`. |
| **D7** | Reserva, confirmación y liberación atómica de inventario por producto y tienda | `UPDATE` condicional `stock - stock_reservado >= cantidad`; conflicto responde `409 STOCK_INSUFICIENTE` con rollback transaccional. |
| **D8** | Backbone asíncrono **RabbitMQ** con topic exchange durable `techretail.eventos` y DLQ | Mensajes `PERSISTENT`, `JacksonJsonMessageConverter` (Jackson 3, `TypePrecedence.INFERRED`), `max-retries=2` y `techretail.dlq`. |
| **D9** | Facturación **SOAP Contract-First** con mock determinista de SUNAT y correlación `idPedido` | `facturacion.xsd` → JAXB `3.1.0` + `/ws/facturacion.wsdl`; RUC terminado en `1` → `RECHAZADA`, resto → `EMITIDA`. |
| **D10** | Registro de servicios **UDDI-like** en `db_esb.servicios_registro` sobre `JdbcTemplate` | `GET` público (*find*), `POST`/`PUT` protegido por `ADMIN` o `X-Service-Key` (*publish*), seed determinista de los 10 servicios y *bind* estático en el BUS. |
| **D11** | Observabilidad transversal y trazabilidad del ciclo de vida (incluyendo devolución controlada) | Actuator `/actuator/health`, sondas cada 30 s en `techretail-monitoreo`, trazas OTLP en Jaeger, logs rotados y transición `FACTURADO → DEVUELTO`. |
| **D12** | Validación temprana de compatibilidad de **Spring Cloud OpenFeign 5.0.3** con Boot 4.1.1 | Verificado en P1 y aplicado en `techretail-pedido` con `FeignErrorDecoder` y timeouts explícitos (`3 s` conexión / `5 s` lectura). |
| **D13** | Administración mínima de usuarios/roles aislada bajo `/api/usuarios/**` solo para `ADMIN` | `GET /api/usuarios` (sin exponer hash BCrypt) y `PUT /api/usuarios/{id}/rol` protegidos en borde y microservicio. |
| **D14** | Contratos congelados versionados (`v1`–`v5`), OpenAPI en servicios REST y colección Postman final | `docs/contratos/contratos-p1.md` (v5), `springdoc-openapi 3.1.0` (`GET` público directo, cerrado en el Gateway) y `techretail-final.json`. |

---

## 2. Diagnóstico As-Is vs. To-Be y Arquitectura SOA Final

### 2.1 Transformación arquitectónica (As-Is → To-Be)

Antes de la adopción de SOA, TechRetail S.A. operaba con sistemas aislados: un monolito web acoplado a una única base de datos, control manual de stock por hojas de cálculo entre sucursales, coordinación de incidencias por mensajería instantánea, duplicidad de fichas de clientes, ausencia de autenticación centralizada, inexistencia de monitoreo proactivo e incompatibilidad directa con el estándar SOAP/XML exigido para comprobantes electrónicos SUNAT.

La arquitectura **To-Be** resuelve cada limitación mediante principios formales de orientación a servicios:

![Comparativa arquitectónica As-Is vs. To-Be](diagramas/as-is-vs-to-be.png)

| Problema As-Is | Principio SOA aplicado | Solución To-Be implementada |
|---|---|---|
| Monolito acoplado y despliegues riesgosos | Bajo acoplamiento, autonomía y alta cohesión | 10 proyectos Spring Boot 4.1.1 independientes con ciclo de despliegue propio. |
| Base de datos compartida con bloqueos cruzados | Encapsulamiento y *Database per Service* | 10 bases de datos PostgreSQL aisladas (`:5433`), cero `JOIN` entre servicios y migraciones Flyway propias. |
| Sobreventa de stock entre canal online y tiendas | Integridad transaccional y atomicidad | `techretail-inventario` con reserva condicional atómica `(idProducto, idTienda)` y alertas automáticas. |
| Incompatibilidad REST/JSON con facturación SOAP/XML | Interoperabilidad de protocolos y mediación ESB | `techretail-facturacion-sunat` Contract-First (WSDL/XSD) + fachada mediadora `POST /api/facturacion/boletas` en el Gateway. |
| Clientes sin visibilidad del estado de compra/alertas | Desacoplamiento temporal por eventos (EDA + SOA) | Topic exchange `techretail.eventos` en RabbitMQ hacia `techretail-notificacion` con idempotencia y DLQ. |
| Credenciales dispersas y falta de trazabilidad | Seguridad en profundidad (*Zero Trust*) y auditoría | Emisión JWT HS256 en `autenticacion`, validación en doble capa, `auditoria_logs` asíncrona y Jaeger OTLP. |
| Caídas silenciosas de servicios | Gobierno SOA, descubrimiento y monitoreo | Catálogo UDDI en `servicios_registro` + sondeo activo cada 30 s en `techretail-monitoreo`. |

### 2.2 Arquitectura SOA en 4 capas y diagrama de componentes

La solución se estructura rigurosamente en las **cuatro capas canónicas de SOA**:

1. **Capa de Presentación / Consumidores:** clientes REST/JSON (aplicaciones web/móviles, Postman/Newman), operadores administrativos (`ADMIN`, `EMPLEADO`) y clientes SOAP directos.
2. **Capa de Integración Empresarial (ESB / BUS — `techretail-gateway :8090`):** punto único de entrada que ejecuta validación JWT de borde, control RBAC, reescritura de cabeceras `Location`, auditoría asíncrona en `db_esb`, catálogo UDDI (`/api/registro/servicios`) y mediación de protocolo JSON ↔ SOAP XML (`/api/facturacion/boletas`).
3. **Capa de Servicios de Negocio y Utilidad:**
   - *Servicio de Proceso (Orquestador):* `techretail-pedido` (`:8083`).
   - *Servicios de Entidad:* `techretail-cliente` (`:8081`), `techretail-producto` (`:8082`), `techretail-inventario` (`:8085`).
   - *Servicios de Tarea:* `techretail-pago` (`:8084`), `techretail-facturacion-sunat` (`:8087`).
   - *Servicios de Utilidad e Infraestructura:* `techretail-autenticacion` (`:8088`), `techretail-notificacion` (`:8086`), `techretail-monitoreo` (`:8089`).
4. **Capa de Datos y Mensajería:** 10 bases de datos en PostgreSQL 16 (`:5433`), broker **RabbitMQ 3.13** (`:5672` / `:15672`) y colector **Jaeger 1.62** (`:4318` / `:16686`).

![Arquitectura de componentes y topología de integración TechRetail SOA](diagramas/orquestacion-componentes.png)

> **Nota sobre versiones reales del stack:** aunque el plan conceptual inicial contemplaba Java 17 y Spring Boot 3.x con 9 servicios, la implementación definitiva evolucionó sobre **Java 21 LTS**, **Spring Boot 4.1.1** (starters modulares `webmvc`, `amqp`, `security`, `opentelemetry`), **Spring Cloud 2025.1.3** (`Gateway Server WebMVC` + `OpenFeign 5.0.3`), **Spring-WS 5.0.2** y **10 módulos ejecutables** (incorporando explícitamente el ESB Gateway como proyecto independiente).

---

## 3. Inventario Detallado de Servicios, Bases de Datos y Rutas del BUS

### 3.1 Catálogo de los 10 módulos implementados

| # | Módulo | Tipo SOA | Puerto | Base de datos | Migraciones Flyway | Protocolo / Stack clave |
|---:|---|---|---:|---|---|---|
| 1 | `techretail-cliente` | Entidad | `8081` | `db_cliente` | `V1` (`clientes`) | REST/JSON, JPA, `springdoc`, `X-Service-Key` |
| 2 | `techretail-producto` | Entidad | `8082` | `db_producto` | `V1` (`categorias`, `productos`), `V2` (seed) | REST/JSON, JPA, Bean Validation, CORP |
| 3 | `techretail-pedido` | Proceso (Saga) | `8083` | `db_pedido` | `V1` (`pedidos`, `pedido_items`), `V2` (saga) | REST/JSON, OpenFeign `5.0.3`, cliente SOAP, AMQP |
| 4 | `techretail-pago` | Tarea | `8084` | `db_pago` | `V1` (`pagos`), `V2` (`id_cliente`, `ultimos4`, idempotencia) | REST/JSON, simulador PCI-safe, AMQP |
| 5 | `techretail-inventario` | Entidad | `8085` | `db_inventario` | `V1` (`inventario`, `reservas`, `alertas`), `V2` (`stock_reservado`, cabecera) | REST/JSON, reserva atómica SQL, AMQP |
| 6 | `techretail-notificacion` | Utilidad | `8086` | `db_notificacion` | `V1` (`notificaciones`), `V2` (`evento_id` único, correlación) | AMQP `@RabbitListener` + DLQ, REST/JSON |
| 7 | `techretail-facturacion-sunat` | Tarea | `8087` | `db_facturacion` | `V1` (`facturas`), `V2` (`id_pedido`, índice único) | **SOAP 1.1 Contract-First** (XSD/WSDL, JAXB `3.1.0`) |
| 8 | `techretail-autenticacion` | Utilidad | `8088` | `db_autenticacion` | `V1` (`usuarios`), `V2` (`id_cliente`) | REST/JSON, BCrypt, emisión JWT HS256 (`jjwt 0.11.5`) |
| 9 | `techretail-monitoreo` | Utilidad | `8089` | `db_monitoreo` | `V1` (`monitoreo_logs`) | REST/JSON, `@Scheduled` health probes, Actuator |
| 10 | `techretail-gateway` | ESB / BUS | `8090` | `db_esb` | `V1` (`auditoria_logs`, `servicios_registro`), `V2` (UDDI + seed 10 servicios) | Gateway WebMVC (servlet), `JdbcTemplate`, fachada SOAP |

### 3.2 Tabla de direccionamiento, mediación y acceso en el ESB (`:8090`)

| Ruta expuesta en el BUS | Método(s) | Destino / Resolución | Formato entrada → salida | Regla de seguridad |
|---|---|---|---|---|
| `/actuator/health`, `/actuator/info` | `GET` | Local (`techretail-gateway`) | JSON | Público |
| `/api/registro/servicios`, `/api/registro/servicios/{nombre}` | `GET` | Local UDDI (`db_esb`) | JSON | Público (*UDDI find*) |
| `/api/registro/servicios`, `/api/registro/servicios/{nombre}` | `POST`, `PUT` | Local UDDI (`db_esb`) | JSON | `ADMIN` o `X-Service-Key` (*UDDI publish*) |
| `/api/auditoria`, `/api/auditoria/resumen` | `GET` | Local Auditoría (`db_esb`) | JSON | `ADMIN`, `EMPLEADO` |
| `/api/facturacion/boletas` | `POST` | Mediación ESB → `facturacion-sunat :8087` | **JSON → SOAP 1.1 XML → JSON** | `ADMIN`, `EMPLEADO` |
| `/ws/facturacion`, `/ws/facturacion.wsdl` | `POST`, `GET` | Proxy SOAP → `facturacion-sunat :8087` | SOAP 1.1 XML / WSDL | `ADMIN`, `EMPLEADO` (y `X-Service-Key` directo) |
| `/api/auth/registro`, `/api/auth/login` | `POST` | Proxy → `autenticacion :8088` | JSON | Público |
| `/api/usuarios`, `/api/usuarios/{id}/rol` | `GET`, `PUT` | Proxy → `autenticacion :8088` | JSON | Exclusivo `ADMIN` |
| `/api/productos/**` | `GET` | Proxy → `producto :8082` | JSON | Público |
| `/api/productos/**` | `POST`, `PUT` | Proxy → `producto :8082` | JSON | Exclusivo `ADMIN` |
| `/api/clientes/**` | `GET`, `POST`, `PUT` | Proxy → `cliente :8081` | JSON | `ADMIN`/`EMPLEADO`; `GET /{id}` admite `CLIENTE` dueño |
| `/api/inventario/**` | `GET`, `POST`, `PUT` | Proxy → `inventario :8085` | JSON | `ADMIN`, `EMPLEADO` |
| `/api/pedidos`, `/api/pedidos/{id}`, `.../devolucion` | `GET`, `POST` | Proxy → `pedido :8083` | JSON | `ADMIN`, `EMPLEADO` o `CLIENTE` dueño (`idCliente`) |
| `/api/pedidos/{id}/estado` | `PUT` | Proxy → `pedido :8083` | JSON | `ADMIN`, `EMPLEADO` (simetría borde + servicio) |
| `/api/pagos/**` | `GET`, `POST` | Proxy → `pago :8084` | JSON | `ADMIN` o `CLIENTE` dueño (`idCliente`) |
| `/api/notificaciones/**` | `GET` | Proxy → `notificacion :8086` | JSON | `ADMIN`, `EMPLEADO` o `CLIENTE` dueño (`idCliente`) |
| `/api/monitoreo/**` | `GET` | Proxy → `monitoreo :8089` | JSON | `ADMIN`, `EMPLEADO` |
| `/internal/**` | `GET`, `POST` | **No enrutado por el BUS** (solo red interna) | JSON | Exclusivo `X-Service-Key` |

---

## 4. Orquestación, Saga y Procesos de Negocio (BPM ↔ SOA)

### 4.1 Proceso 1 — Compra Online con Saga síncrona y compensaciones

`techretail-pedido` ejecuta la saga completa en una sola invocación `POST /api/pedidos`, separando cada hito en transacciones cortas (`PedidoPersistenciaService`) para no retener conexiones JDBC durante llamadas remotas y asegurar la durabilidad de los estados compensados:

1. **Validación de identidad y cliente:** obtiene `idCliente` del JWT (para `CLIENTE`) o del cuerpo (para `ADMIN`/`EMPLEADO`) y verifica `estado == ACTIVO` vía `GET /internal/clientes/{id}` (`X-Service-Key`).
2. **Consulta oficial de catálogo y cálculo D4:** obtiene precios vigentes en `GET /api/productos/{id}`, rechaza productos inexistentes (`404`) o no disponibles (`409 PRODUCTO_NO_DISPONIBLE`) y calcula `total`, `subtotal = total / 1.18` e `igv = total - subtotal`.
3. **Reserva atómica de stock:** crea el pedido en `PENDIENTE` y llama a `POST /internal/inventario/reservas`. Si el stock no alcanza, marca el pedido `CANCELADO` y devuelve `409 STOCK_INSUFICIENTE` sin dejar reservas huérfanas.
4. **Cobro idempotente y compensación de inventario:** invoca `POST /internal/pagos` con `Idempotency-Key`. Si el simulador devuelve `RECHAZADO` (tarjeta terminada en `0001`) o ocurre un fallo técnico, **ejecuta la compensación `POST /internal/inventario/reservas/{id}/liberar`** y persiste `PAGO_RECHAZADO`.
5. **Confirmación definitiva de stock:** aprobado el cobro, ejecuta `POST /internal/inventario/reservas/{id}/confirmar`, descontando `stock` físico y `stock_reservado`.
6. **Emisión SOAP en SUNAT y tolerancia a fallos:** resuelve el RUC de 11 dígitos (`ruc` explícito → RUC del cliente → RUC genérico `20000000000` para clientes con DNI/CE) e invoca `/ws/facturacion`. Si falla SOAP o SUNAT rechaza (RUC terminado en `1`), **no revierte el cobro ni el stock confirmado**: registra `FACTURACION_PENDIENTE` para reconciliación administrativa (`PUT /api/pedidos/{id}/estado`).
7. **Cierre y notificación asíncrona:** con factura `EMITIDA`, guarda `numeroFactura`, marca `FACTURADO` y publica `pedido.confirmado` en RabbitMQ.

![Flujo del Proceso 1: Saga de Compra Online y Compensaciones](diagramas/proceso-compra.png)

![Secuencia completa de extremo a extremo a través del ESB](diagramas/secuencia-esb-completa.png)

### 4.2 Proceso 2 — Devolución Controlada de Pedido

El endpoint `POST /api/pedidos/{id}/devolucion` materializa la transición controlada de postventa: valida propiedad del recurso (`CLIENTE` dueño o personal `ADMIN`/`EMPLEADO`), exige que el pedido se encuentre estrictamente en estado `FACTURADO` (respondiendo `409 Conflict` si está en `PAGO_RECHAZADO`, `CANCELADO` o `FACTURACION_PENDIENTE`), registra el motivo con marca temporal y es idempotente ante reintentos cuando ya figura `DEVUELTO`.

![Flujo del Proceso 2: Devolución Controlada](diagramas/proceso-devolucion.png)

### 4.3 Proceso 3 — Alerta de Stock Bajo y Reabastecimiento B2B

Cada reserva confirmada o ajuste administrativo en `techretail-inventario` evalúa si `stockDisponible <= stockMinimo`. Cuando se cruza el umbral, registra una alerta única en estado `PENDIENTE` por `(idProducto, idTienda)` (evitando tormentas de alertas duplicadas), la expone para operaciones B2B en `GET /api/inventario/alertas` y publica asíncronamente el evento `stock.bajo` hacia la cola `techretail.alertas`, consumida por `techretail-notificacion` para alertar a los operadores `ADMIN`/`EMPLEADO`.

![Flujo del Proceso 3: Detección y Alerta Asíncrona de Stock Bajo](diagramas/proceso-stock-bajo.png)

---

## 5. Interoperabilidad SOAP/WSDL, Mediación JSON↔XML, UDDI y Mensajería

### 5.1 Servicio SOAP Contract-First (`techretail-facturacion-sunat`) y Fachada ESB

El servicio de facturación parte del esquema maestro `src/main/resources/wsdl/facturacion.xsd` (`namespace="http://techretail.com/facturacion"`), desde el cual `jaxb2-maven-plugin 3.1.0` genera las clases Jakarta XML Binding en tiempo de compilación y `DefaultWsdl11Definition` publica dinámicamente el contrato WSDL en `/ws/facturacion.wsdl` y `/ws/facturacion?wsdl` (capturado fielmente en `docs/wsdl/facturacion.wsdl`). Las reglas de negocio validan RUC de 11 dígitos, monto positivo y descripción no vacía; cualquier violación produce un `SOAP-ENV:Client` Fault con razón `Solicitud de factura invalida` y elemento `<fac:detalle>`.

Para desacoplar a los consumidores modernos del protocolo XML/SOAP (equivalente funcional de transformación XSLT en el ESB), `techretail-gateway` expone localmente **`POST /api/facturacion/boletas`**:

- Recibe JSON limpio `{ruc, monto, descripcion, idPedido}`, valida con Bean Validation (`400`) y construye el sobre SOAP 1.1 escapando caracteres XML.
- Invoca `SERVICIO_FACTURACION_URL/ws/facturacion` autenticándose con `X-Service-Key`.
- Parsea la respuesta con `DocumentBuilderFactory` endurecido contra **XXE** (`disallow-doctype-decl=true`, `external-general-entities=false`, `FEATURE_SECURE_PROCESSING=true`), devolviendo JSON estructurado (`200 OK`) o traduciendo `SOAP-ENV:Client` Fault a `400` e indisponibilidad aguas abajo a `502 Bad Gateway`.

### 5.2 Catálogo de Descubrimiento UDDI (`servicios_registro`)

Implementado directamente en `techretail-gateway` sobre `JdbcTemplate` y `db_esb.servicios_registro` (sin introducir JPA en el ESB):

- **Seed inicial (`V2__expand_and_seed_servicios_registro.sql`):** precarga de forma determinista los 10 servicios con su URL, protocolo (`REST`/`SOAP`), formato (`JSON`/`XML`), URL de WSDL (para Facturación), versión y estado `ACTIVO`.
- **Operaciones UDDI:** *find* público mediante `GET /api/registro/servicios` y `GET /api/registro/servicios/{nombre}` (`404` si no existe); *publish* y ciclo de vida (`ACTIVO`/`INACTIVO`) mediante `POST /api/registro/servicios` (`201`, duplicado → `409`) y `PUT /api/registro/servicios/{nombre}` protegidos dualmente con rol `ADMIN` o `X-Service-Key`.

### 5.3 Backbone RabbitMQ, Serialización Desacoplada, DLQ e Idempotencia

La mensajería asíncrona opera sobre el topic exchange durable `techretail.eventos` con mensajes persistentes (`deliveryMode=PERSISTENT`) y sobre estándar `{eventId, tipo, version, timestamp, payload}`:

- **Desacoplamiento entre paquetes Java (Spring Boot 4 / Jackson 3):** `JacksonJsonMessageConverter` se configura con `DefaultJacksonJavaTypeMapper` y **`TypePrecedence.INFERRED`** explícito, permitiendo que cada microservicio mantenga sus propios records sin acoplarse al encabezado `__TypeId__` del productor.
- **Topología y Dead-Letter Queue:** `techretail.notificaciones` (`pedido.confirmado`, `pago.aprobado`) y `techretail.alertas` (`stock.bajo`) declaran `x-dead-letter-exchange=techretail.eventos.dlx` hacia la cola durable `techretail.dlq`. En `application.properties` se configura `default-requeue-rejected=false` y reintentos exponenciales acotados (`spring.rabbitmq.listener.simple.retry.max-retries=2`), impidiendo bucles infinitos ante mensajes corruptos.
- **Idempotencia del consumidor:** `notificaciones.evento_id` posee índice único (`ux_notificaciones_evento_id`); si un mensaje reentregado repite `eventId`, `NotificacionService` lo descarta limpiamente sin lanzar excepción hacia la DLQ.

---

## 6. Seguridad en Profundidad y Observabilidad Distribuida

### 6.1 Modelo Zero Trust y Endurecimiento de Borde

1. **Doble validación JWT HS256 (fail-closed):** tanto `techretail-gateway` como los 9 servicios aguas abajo verifican firma criptográfica (`>= 32 bytes`), emisor (`techretail-auth`), expiración obligatoria y catálogo cerrado de roles. Enviar una cabecera `Authorization` malformada o un token inválido incluso hacia rutas públicas se rechaza con `401` JSON.
2. **Propiedad por `idCliente` y aislamiento `/internal/**`:** un `CLIENTE` jamás puede inspeccionar recursos de otro cliente (`403`), ni se reutiliza su JWT para operaciones privilegiadas internas, las cuales exigen `X-Service-Key`.
3. **Protección de datos de pago (D6):** `Pago` no mapea las columnas sensibles heredadas; solo persiste `ultimos4` y `referencia`, verificado con consultas SQL directas en pruebas.
4. **Endurecimiento HTTP (`CORP`, `LocationRewriteFilter` y Swagger):**
   - Respuestas normales y errores de seguridad incluyen `Cross-Origin-Resource-Policy: same-origin`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cache-Control: no-store`.
   - `LocationRewriteFilter` intercepta `setHeader`/`addHeader`/`sendRedirect` antes del commit servlet y sustituye cualquier origen interno (`http://localhost:8082/...`) por el origen público del Gateway (`http://localhost:8090/...`).
   - Las 10 clases `*Application` excluyen `UserDetailsServiceAutoConfiguration` y los endpoints `/v3/api-docs` / `/swagger-ui` se permiten únicamente por `GET` directo en los 6 servicios REST con `springdoc` (permaneciendo bloqueados con `401` en `:8090`).

### 6.2 Observabilidad: Salud, Auditoría, Logs Rotados y Trazas en Jaeger

- **Sondeo activo (`techretail-monitoreo`):** consulta cada 30 s `/actuator/health` de los otros 9 módulos, almacena latencia y estado en `db_monitoreo.monitoreo_logs` y los expone en `/api/monitoreo/estado` e `/historial`.
- **Auditoría no bloqueante (`techretail-gateway`):** `AuditFilter` captura método, ruta, servicio destino, usuario, rol, código HTTP y duración, delegando la inserción en `db_esb.auditoria_logs` a un `ThreadPoolTaskExecutor` acotado (`auditExecutor`).
- **Logging rotado:** los 10 módulos cuentan con `logback-spring.xml` con rotación por tamaño/fecha fuera del perfil `test`.
- **Trazabilidad distribuida OpenTelemetry → Jaeger:** los 10 servicios propagan contexto W3C (`traceparent`) por HTTP/OpenFeign y exportan spans por OTLP/HTTP (`:4318`). En la validación en vivo sobre Docker, `GET http://localhost:16686/api/services` confirmó **`total: 10` servicios activos** registrando trazas extremo a extremo.

---

## 7. Evidencia Consolidada de Pruebas Automatizadas y Corrida E2E

### 7.1 Suite unitaria y de integración sin Docker (`.\scripts\test-all.ps1`)

Los 10 módulos ejecutan sus migraciones Flyway reales contra H2 en modo PostgreSQL, con mocks/stubs deterministas para Feign, SOAP y RabbitMQ:

| Módulo | P1 | P2 | P3 | P4 | P5 | P6 / Final | Fallos / Errores |
|---|---:|---:|---:|---:|---:|---:|:---:|
| `techretail-gateway` | 27 | 27 | 27 | 27 | 27 | **40** | 0 / 0 |
| `techretail-autenticacion` | 26 | 40 | 40 | 40 | 40 | **40** | 0 / 0 |
| `techretail-producto` | 40 | 40 | 40 | 40 | 40 | **40** | 0 / 0 |
| `techretail-monitoreo` | 25 | 25 | 25 | 25 | 25 | **25** | 0 / 0 |
| `techretail-cliente` | 6 | 27 | 27 | 27 | 27 | **27** | 0 / 0 |
| `techretail-pedido` | 6 | 6 | 6 | 8 | 26 | **27** | 0 / 0 |
| `techretail-pago` | 7 | 7 | 30 | 32 | 35 | **35** | 0 / 0 |
| `techretail-inventario` | 7 | 27 | 27 | 29 | 29 | **29** | 0 / 0 |
| `techretail-notificacion` | 6 | 6 | 6 | 31 | 31 | **31** | 0 / 0 |
| `techretail-facturacion-sunat` | 7 | 7 | 27 | 27 | 27 | **27** | 0 / 0 |
| **Total consolidado (10/10 OK)** | **157** | **212** | **255** | **286** | **307** | **321** | **0 / 0** |

### 7.2 Validación End-to-End en vivo con Docker y Newman (`techretail-final.json`)

Con PostgreSQL (`:5433`), RabbitMQ (`:5672`), Jaeger (`:16686`) y los 10 JARs empaquetados iniciados mediante `.\scripts\start-all.ps1 -Build -StartInfra`, se ejecutó la colección completa `docs/postman_collection/techretail-final.json` (13 carpetas `00`–`12`):

| Métrica Newman (corrida real P7B) | Resultado ejecutado | Fallos |
|---|---:|---:|
| Iteraciones completas | `1` | `0` |
| Peticiones HTTP totales (`91` ítems + `1` sub-request asíncrono) | `92` | `0` |
| `prerequest-scripts` ejecutados | `8` | `0` |
| `test-scripts` ejecutados | `91` | `0` |
| **Aserciones verificadas (`pm.test`)** | **`179`** | **`0`** |
| Duración total / Datos recibidos | `28.8 s` / `479.37 kB` | — |
| Latencia media / mínima / máxima | `79 ms` / `3 ms` / `1619 ms` | — |

---

## 8. Evaluación de Seguridad Dinámica (DAST) con OWASP ZAP

Se ejecutó `.\docs\zap\run-zap-scan.ps1` con **OWASP ZAP 2.17.0** (`zap-api-scan.py`) inyectando un token `ADMIN` real contra `http://localhost:8090` a partir del contrato ampliado `docs/zap/openapi-gateway.yaml` (v2.0.0, 28 rutas / 40 operaciones, cubriendo los 10 servicios, UDDI, fachada JSON-SOAP y WSDL).

### 8.1 Comparativa directa: Avance 3 (Semana 15) vs. Entrega Final (Semana 18)

| Indicador DAST (OWASP ZAP) | Avance 3 (`16/11/2026`) | Entrega Final (`25/11/2026`) | Evolución / Remediación aplicada |
|---|---:|---:|---|
| Operaciones OpenAPI / URLs exploradas | `12` ops / `50` URLs | **`44` URLs imp. / `133` URLs (`219` endpoints)** | Cobertura ampliada **+338 %** a los 10 servicios, UDDI, SOAP y fachada. |
| Reglas superadas en `zap-api-scan.py` | Con advertencias Low | **`PASS: 120` \| `FAIL: 0` \| `WARN: 0`** (`exit 0`) | 100 % de reglas activas y pasivas aprobadas sin fallos ni warnings. |
| Alertas **High (Alto)** | `0` | **`0`** | Sin vulnerabilidades críticas ni altas. |
| Alertas **Medium (Medio)** | `0` | **`0`** | Sin vulnerabilidades medias (XXE, inyección SQL/XML, CORS, auth bypass). |
| Alertas **Low (Bajo)** | `2` (`100000` Server Error `500` + `90004` CORP faltante) | **`0`** | **100 % eliminadas:** `DataIntegrityViolationException → 409`, rechazo de `0x00 → 400`, `CORP: same-origin` y `LocationRewriteFilter`. |
| Alertas **Informational** (en `zap-report.md`) | `2` (`100000` 4xx + `10049` Non-Storable) | **`3` informativas de protocolo** (`0` WARN/FAIL en CLI) | Comportamiento defensivo intencional: `4xx` ante fuzzing (`100000`), `Cache-Control: no-store` (`10049`) y detección del contrato `/ws/facturacion.wsdl` autenticado (`90030`). |

Los cuatro artefactos verificables del escaneo final quedan versionados en `docs/zap/reports/zap-report.{html,md,json,pdf}`.

---

## 9. Matriz de Cobertura del Sílabo y Checklist del Plan

| Unidad / Bloque del Sílabo (`PLAN_PROYECTO_SOA.md`) | Evidencia concreta en el repositorio | Estado |
|---|---|---|
| **U1 — Fundamentos, ciclo de vida, tipos de servicio y principios SOA** | 10 servicios clasificados (entidad, tarea, utilidad, proceso y ESB), *stateless*, bajo acoplamiento y contratos congelados `v1`–`v5`. | **100 % Cumplido** |
| **U1 — XML, XSD, WSDL, SOAP, JSON y transformación equivalente a XSLT** | `facturacion.xsd`, `docs/wsdl/facturacion.wsdl`, `FacturacionEndpoint` y mediador JSON↔SOAP `FacturacionSoapFacadeClient`. | **100 % Cumplido** |
| **U1 / U3 — Registro de Servicios UDDI (`publish / find / bind`)** | `db_esb.servicios_registro`, `ServicioRegistroController` (`GET`/`POST`/`PUT`), seed de 10 servicios y tabla de rutas del BUS. | **100 % Cumplido** |
| **U1 / U2 — Sincronismo vs. Asincronismo y Composición de Servicios** | OpenFeign `5.0.3` + SOAP síncrono frente a RabbitMQ `techretail.eventos` + `techretail.dlq` e idempotencia. | **100 % Cumplido** |
| **U2 — Inventario de Servicios, Capas SOA y Enterprise Service Bus** | Arquitectura de 4 capas, 10 BDs independientes con Flyway, `techretail-gateway` con auditoría, `LocationRewriteFilter` y CORP. | **100 % Cumplido** |
| **U3 — Modelos Contract-First y Code-First** | Contract-First en Facturación (`jaxb2-maven-plugin 3.1.0`) y Code-First con `springdoc-openapi 3.1.0` en los servicios REST. | **100 % Cumplido** |
| **U3 — BPM, Orquestación, B2B e Integridad Compensatoria** | Saga en `PedidoService` (compra, compensaciones de stock/pago/SOAP, devolución `DEVUELTO` y alertas `stock.bajo` B2B) + 6 diagramas PNG. | **100 % Cumplido** |
| **U3 — Seguridad, Monitoreo, Auditoría y Pruebas** | JWT Zero Trust + `idCliente` + `X-Service-Key`, `monitoreo_logs`, `auditoria_logs`, Jaeger (`10/10`), `321` tests + `179` aserciones Newman + ZAP `0` alertas de riesgo. | **100 % Cumplido** |

---

## 10. Lecciones Aprendidas y Conclusiones

### 10.1 Lecciones aprendidas de ingeniería

1. **Migración real a Spring Boot 4.1.1 y Jackson 3:** la modularización de starters en Boot 4 trasladó clases clave (`UserDetailsServiceAutoConfiguration` a `org.springframework.boot.security.autoconfigure`, `@AutoConfigureMockMvc` a `webmvc.test.autoconfigure`) y renombró propiedades de reintento AMQP (`spring.rabbitmq.listener.simple.retry.max-retries` en lugar de `max-attempts`). Validar las propiedades contra `@ConfigurationProperties` en tests evitó fallos silenciosos hacia la DLQ.
2. **Transacciones cortas en sagas distribuidas:** aislar cada cambio de estado de `Pedido` en transacciones independientes evitó retener conexiones HikariCP durante llamadas HTTP/SOAP y garantizó que las compensaciones (`CANCELADO`, `PAGO_RECHAZADO`, `FACTURACION_PENDIENTE`) quedaran grabadas de forma determinista.
3. **Suite 100 % reproducible sin Docker:** mantener H2 en modo PostgreSQL con las migraciones Flyway reales y `auto-startup=false` para listeners AMQP permitió ejecutar **321 pruebas** en minutos en cualquier máquina antes de validar contra Docker real.
4. **Seguridad desplazada a la izquierda (*Shift-Left DAST*):** integrar OWASP ZAP desde el Avance 3 permitió corregir a tiempo fugas de códigos `500`, cabeceras `CORP` y puertos internos en `Location`, llegando a la entrega final con **cero alertas de riesgo** sobre 133 URLs.

### 10.2 Conclusiones finales

1. Se cumplió al **100 %** el objetivo académico y técnico del proyecto **TechRetail SOA**, entregando 10 módulos independientes, interoperables (REST/JSON, SOAP/WSDL y AMQP) y respaldados por 10 bases de datos aisladas.
2. El patrón **Saga Orquestada** combinado con idempotencia (`Idempotency-Key` en Pedido y Pago, `evento_id` en Notificación) demostró preservar la consistencia eventual del negocio frente a rechazos de tarjeta, quiebres de stock concurrentes e indisponibilidad del facturador SOAP sin perder cobros ni dejar reservas huérfanas.
3. La combinación de **Zero Trust JWT + `X-Service-Key`**, auditoría asíncrona en el ESB, monitoreo activo y trazabilidad OpenTelemetry en Jaeger dota a la plataforma de garantías operativas y de seguridad propias de un entorno empresarial productivo.
