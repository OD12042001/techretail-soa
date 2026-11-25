# TechRetail SOA

Plataforma de comercio electrónico y gestión omnicanal de **TechRetail S.A.** construida con una **Arquitectura Orientada a Servicios (SOA)**: **diez módulos Spring Boot 4.1.1 independientes** (9 servicios de dominio/utilidad + 1 Enterprise Service Bus / API Gateway), interoperabilidad heterogénea (**REST/JSON**, **SOAP 1.1 Contract-First** con XSD/WSDL, **fachada mediadora JSON ↔ XML** y **mensajería asíncrona RabbitMQ con DLQ**), catálogo de servicios **UDDI**, seguridad **Zero Trust** (JWT HS256 + `X-Service-Key`), trazabilidad distribuida con **OpenTelemetry / Jaeger** y aislamiento estricto de datos (*Database per Service* sobre PostgreSQL + Flyway).

Proyecto académico del curso **Arquitectura Orientada al Servicio (`100000SI84`)**.

> [!TIP]
> **Puntos de entrada recomendados:**
> - [**Informe Final del Proyecto (`docs/Informe_Final_TechRetail_SOA.md`)**](docs/Informe_Final_TechRetail_SOA.md) y [**Presentación Final Marp (`docs/presentacion_final.md`)**](docs/presentacion_final.md) — Entregables integrales de cierre (Semana 18) con arquitectura, procesos BPM/SOA, matriz de pruebas y auditoría OWASP ZAP.
> - [**Contratos Congelados v5 (`docs/contratos/contratos-p1.md`)**](docs/contratos/contratos-p1.md) — Especificación exacta de DTOs, cabeceras, eventos RabbitMQ, WSDL/SOAP, UDDI y códigos de error.
> - [**Guía de Proyecto (`docs/Guia_Proyecto.md`)**](docs/Guia_Proyecto.md) y [**Documento Técnico (`docs/Documento_Tecnico.md`)**](docs/Documento_Tecnico.md) — Guía didáctica de arranque y referencia de arquitectura base.

## Estado del proyecto (Entrega Final — 100 % completado)

Las fases **P0 a P7B** están finalizadas y verificadas tanto en aislamiento (sin Docker) como en vivo sobre infraestructura contenerizada:

| Dimensión | Resultado verificado | Estado |
|---|---|---|
| **Módulos SOA** | **10 / 10 servicios implementados** y operativos (`8081`–`8090`), 10 bases PostgreSQL con Flyway (`ddl-auto=validate`) | Completo |
| **Pruebas unitarias e integración** | **321 tests en verde** (`0` fallos, `0` errores, `0` omitidos) ejecutables 100 % sin Docker (`.\scripts\test-all.ps1`) | Completo |
| **Pruebas E2E en vivo (Newman)** | **92 peticiones HTTP / 179 aserciones en verde** (`0` fallos, promedio `79 ms`) con `techretail-final.json` | Completo |
| **Observabilidad distribuida** | **10 / 10 servicios** exportando trazas OTLP a **Jaeger** + sondeos activos en `techretail-monitoreo` + logs rotados | Completo |
| **Seguridad DAST (OWASP ZAP 2.17.0)** | **0 High · 0 Medium · 0 Low** (`120 PASS`, `exit code 0` sobre `133` URLs escaneadas contra `:8090`) | Completo |

## Módulos del ecosistema

Cada carpeta es un proyecto Maven **autónomo** con su propio `mvnw` (sin reactor padre ni librería compartida):

| Módulo | Puerto | Base de datos | Rol SOA | Capacidades implementadas |
|---|---:|---|---|---|
| `techretail-cliente` | 8081 | `db_cliente` | Entidad | CRUD de clientes, unicidad DNI/email (`409`), baja lógica, *ownership* `idCliente` y `/internal/clientes/{id}` |
| `techretail-producto` | 8082 | `db_producto` | Entidad | Catálogo y categorías (`GET` público, escritura `ADMIN`), rechazo `0x00` y `CORP: same-origin` |
| `techretail-pedido` | 8083 | `db_pedido` | Proceso (Saga) | Orquestación de compra (OpenFeign + SOAP), cálculo IGV incluido, compensaciones, devolución y evento `pedido.confirmado` |
| `techretail-pago` | 8084 | `db_pago` | Tarea | Simulador determinista sin persistir PAN/CVV (`ultimos4`), `Idempotency-Key`, `/internal/pagos` y evento `pago.aprobado` |
| `techretail-inventario` | 8085 | `db_inventario` | Entidad | Stock multi-tienda, reserva/confirmación/liberación atómica (`409` sin sobreventa) y evento `stock.bajo` |
| `techretail-notificacion` | 8086 | `db_notificacion` | Utilidad | Consumidor RabbitMQ (`notificaciones` y `alertas`), DLQ `techretail.dlq`, idempotencia por `evento_id` y consultas REST |
| `techretail-facturacion-sunat` | 8087 | `db_facturacion` | Tarea (SOAP) | Servicio **SOAP 1.1 Contract-First** (`facturacion.xsd` / WSDL, JAXB `3.1.0`), mock determinista SUNAT y correlación `idPedido` |
| `techretail-autenticacion` | 8088 | `db_autenticacion` | Utilidad | Registro, login BCrypt, emisión JWT HS256 (con claim `idCliente`), usuarios demo y gestión `/api/usuarios` (`ADMIN`) |
| `techretail-monitoreo` | 8089 | `db_monitoreo` | Utilidad | Sondas periódicas `/actuator/health` hacia los otros 9 servicios y API de estado/historial |
| `techretail-gateway` | 8090 | `db_esb` | ESB / BUS | Enrutamiento central, JWT, auditoría asíncrona, registro **UDDI** (`/api/registro/servicios`), fachada **JSON ↔ SOAP** (`/api/facturacion/boletas`) y `LocationRewriteFilter` |

Todo el tráfico externo de clientes ingresa exclusivamente por el Gateway (`http://localhost:8090`).

## Tecnologías

- **Java 21** y **Spring Boot 4.1.1** (starters modulares `spring-boot-starter-webmvc`, `spring-boot-starter-*-test`)
- **Spring Cloud 2025.1.3**: **Gateway Server WebMVC** (servlet) y **OpenFeign 5.0.3** (clientes declarativos con timeouts y `ErrorDecoder`)
- **Spring-WS** + **JAXB 3.1.0** (`jaxb2-maven-plugin`) para facturación electrónica **SOAP 1.1 Contract-First**
- **RabbitMQ 3.13** con topic exchange durable `techretail.eventos`, *Dead-Letter Queue* (`techretail.dlq`), reintentos acotados y **Jackson 3** (`JacksonJsonMessageConverter` con `TypePrecedence.INFERRED`)
- **Spring Security** stateless con **JWT HS256** (`jjwt` 0.11.5) para tráfico humano y cabecera **`X-Service-Key`** en tiempo constante para tráfico interno (`/internal/**`)
- **Spring Data JPA**, **JdbcTemplate** (en el ESB) y **Bean Validation**
- **PostgreSQL 16** en ejecución real (`localhost:5433`) y **H2** en memoria (`MODE=PostgreSQL`) en el perfil `test`
- **Flyway** para versionamiento de esquemas (`spring.jpa.hibernate.ddl-auto=validate` en los servicios JPA)
- **OpenTelemetry** (Micrometer Tracing + OTLP HTTP) y **Jaeger 1.62.0** para trazabilidad distribuida
- **springdoc-openapi 3.1.0** en los servicios de dominio REST
- **JUnit 5**, **MockMvc**, **Mockito**, **MockWebServiceClient**, **MockRestServiceServer**, **Newman** y **OWASP ZAP**

## Prerrequisitos

| Herramienta | Versión | Uso |
|---|---|---|
| JDK | 21 | Compilar y ejecutar los 10 módulos (cada uno incluye `mvnw` / `mvnw.cmd`) |
| Docker y Docker Compose | recientes | PostgreSQL, RabbitMQ, Jaeger, pgAdmin y escaneo OWASP ZAP |
| Node.js (`npx`) | 18+ (opcional) | Ejecutar la colección E2E con Newman o regenerar diagramas/slides |
| Git | cualquiera | Control de versiones |

> [!NOTE]
> La suite completa de **321 pruebas automatizadas (`.\scripts\test-all.ps1`) no requiere Docker** ni servicios levantados.

## Infraestructura local (Docker Compose)

Desde la raíz del repositorio:

```powershell
docker compose up -d postgres rabbitmq jaeger
```

| Contenedor / Servicio | URL / Puerto en el host | Credenciales de desarrollo |
|---|---|---|
| PostgreSQL 16 (10 bases de datos) | `localhost:5433` (`5433 -> 5432`) | `techretail` / `techretail123` |
| RabbitMQ (AMQP) | `localhost:5672` | `guest` / `guest` |
| RabbitMQ (Management UI) | http://localhost:15672 | `guest` / `guest` |
| Jaeger (UI de trazas y `/api/services`) | http://localhost:16686 | — |
| Jaeger (Colector OTLP) | `localhost:4318` (HTTP) / `localhost:4317` (gRPC) | — |
| pgAdmin (opcional: `docker compose up -d pgadmin`) | http://localhost:5050 | `admin@techretail.com` / `admin` |

- PostgreSQL publica `5433:5432` en el host para convivir sin conflicto con instalaciones nativas en `5432`.
- `docker/postgres-init.sql` crea las 10 bases de datos en la primera inicialización del volumen (`docker compose down -v` para recrear desde cero).

## Configuración y variables de entorno

Todos los módulos usan `src/main/resources/application.properties` con valores por defecto listos para desarrollo local:

| Variable | Por defecto | Módulos que la usan | Descripción |
|---|---|---|---|
| `DB_HOST` / `DB_PORT` | `localhost` / `5433` | todos | Host y puerto de PostgreSQL |
| `DB_USER` / `DB_PASSWORD` | `techretail` / `techretail123` | todos | Credenciales de PostgreSQL |
| `JWT_SECRET` | secreto local (>= 32 bytes) | los 10 módulos | Clave simétrica HS256 compartida en todo el ecosistema |
| `JWT_ISSUER` | `techretail-auth` | los 10 módulos | Emisor validado en cada token JWT |
| `JWT_EXPIRATION_MINUTES` | `60` | `autenticacion` | Vigencia de los tokens emitidos |
| `AUTH_DEMO_USERS` | `true` | `autenticacion` | Siembra usuarios de demostración al iniciar |
| `INTERNAL_SERVICE_KEY` | `techretail-internal-dev-key-change-me` | `gateway`, `pedido`, `cliente`, `inventario`, `pago`, `facturacion-sunat` | Clave compartida para rutas `/internal/**`, SOAP interno y escritura UDDI |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` | `pedido`, `pago`, `inventario`, `notificacion` | Broker AMQP de eventos de dominio |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest` / `guest` | `pedido`, `pago`, `inventario`, `notificacion` | Credenciales AMQP |
| `FACTURACION_RUC_GENERICO` | `20000000000` | `pedido` | RUC de respaldo cuando el comprador tiene `DNI` o `CE` |
| `SERVICIO_<NOMBRE>_URL` | `http://localhost:<puerto>` | `gateway`, `pedido`, `monitoreo` | URL base de cada microservicio destino |
| `MONITOREO_INTERVALO_MS` / `MONITOREO_TIMEOUT_MS` | `30000` / `2000` | `monitoreo` | Frecuencia y timeout de sondeos de salud |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318/v1/traces` | los 10 módulos | Colector OTLP/HTTP de trazas distribuidas |
| `OTEL_SAMPLING_PROBABILITY` | `1.0` | los 10 módulos | Probabilidad de muestreo (`1.0` = 100 % en desarrollo) |

> [!WARNING]
> Las credenciales y claves por defecto están destinadas exclusivamente a desarrollo local. En cualquier entorno compartido define `JWT_SECRET`, `INTERNAL_SERVICE_KEY`, `DB_PASSWORD`, `RABBITMQ_PASSWORD` y `AUTH_DEMO_USERS=false`.

### Usuarios de demostración

Al arrancar con `AUTH_DEMO_USERS=true`, `techretail-autenticacion` aprovisiona tres cuentas base (el registro público `POST /api/auth/registro` solo crea cuentas con rol `CLIENTE`):

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin@techretail.pe` | `Admin123!` | `ADMIN` |
| `empleado@techretail.pe` | `Empleado123!` | `EMPLEADO` |
| `cliente@techretail.pe` | `Cliente123!` | `CLIENTE` |

## Compilar, ejecutar y verificar

### 1. Ejecutar las 321 pruebas automatizadas (sin Docker)

Desde la raíz del repositorio:

```powershell
.\scripts\test-all.ps1
```

Para ejecutar las pruebas de un único módulo:

```powershell
cd techretail-pedido
.\mvnw.cmd test
```

### 2. Levantar y detener todo el ecosistema en vivo (1 comando)

El script `start-all.ps1` levanta opcionalmente Docker, empaqueta los `.jar` con `-Build`, inicia los 10 microservicios con memoria acotada (`-Xmx224m`) en el orden óptimo (`gateway` antes de `monitoreo`) y verifica que los 10 respondan `UP` en `/actuator/health`:

```powershell
# Levantar infraestructura Docker + compilar + iniciar los 10 servicios
.\scripts\start-all.ps1 -Build -StartInfra

# Detener limpiamente los 10 procesos Java y apagar contenedores Docker
.\scripts\stop-all.ps1 -StopInfra
```

Los logs de arranque y archivos `.pid` se guardan en `logs/run/`.

### 3. Validación E2E con Newman, Jaeger y OWASP ZAP

Con el ecosistema levantado mediante `start-all.ps1`:

```powershell
# Suite E2E completa (91 casos / 92 requests / 179 aserciones)
npx --yes newman run docs\postman_collection\techretail-final.json --delay-request 150

# Verificar los 10 servicios reportando trazas en Jaeger
Invoke-RestMethod http://localhost:16686/api/services

# Escaneo activo DAST de API contra el Gateway (:8090)
.\docs\zap\run-zap-scan.ps1
```

## Prueba rápida desde PowerShell

```powershell
# 1. Autenticación como ADMIN en el Gateway (:8090)
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8090/api/auth/login `
  -ContentType 'application/json' `
  -Body '{"usuario":"admin@techretail.pe","password":"Admin123!"}'
$headers = @{ Authorization = "Bearer $($login.token)" }

# 2. Consulta pública del catálogo de productos y del registro UDDI
Invoke-RestMethod http://localhost:8090/api/productos
Invoke-RestMethod http://localhost:8090/api/registro/servicios

# 3. Mediación REST JSON -> SOAP XML hacia Facturación SUNAT
Invoke-RestMethod -Method Post -Uri http://localhost:8090/api/facturacion/boletas `
  -Headers $headers -ContentType 'application/json' `
  -Body '{"ruc":"20601234560","razonSocial":"Cliente Demo SAC","montoTotal":118.00}'
```

## Resumen de endpoints en el Gateway (`http://localhost:8090`)

| Dominio / Servicio | Rutas principales | Control de acceso en el borde |
|---|---|---|
| **Autenticación** | `POST /api/auth/registro`, `POST /api/auth/login` | Público |
| **Usuarios** | `GET /api/usuarios`, `PUT /api/usuarios/{id}/rol` | `ADMIN` |
| **Clientes** | `POST/GET/PUT /api/clientes/**`, `DELETE /api/clientes/{id}` | Autenticado (`DELETE` solo `ADMIN`; `CLIENTE` acotado a su `idCliente`) |
| **Productos** | `GET /api/productos/**` · `POST/PUT /api/productos/**` | `GET` público · Escritura `ADMIN` |
| **Inventario** | `POST /api/inventario`, `GET /api/inventario/stock/{idProducto}`, `PUT /api/inventario/ajustar` | `ADMIN`, `EMPLEADO` |
| **Pedidos (Saga)** | `POST /api/pedidos`, `GET /api/pedidos/**`, `POST /api/pedidos/{id}/devolucion`, `PUT /api/pedidos/{id}/estado` | Autenticado (`CLIENTE` acotado a su `idCliente`; `PUT /estado` solo `ADMIN`/`EMPLEADO`) |
| **Pagos** | `POST /api/pagos`, `GET /api/pagos/**` | `ADMIN`, `CLIENTE` (con *ownership* `idCliente`) |
| **Facturación (SOAP)** | `POST /ws/facturacion`, `GET /ws/facturacion.wsdl` | `ADMIN`, `EMPLEADO` |
| **Facturación (Fachada)** | `POST /api/facturacion/boletas` (mediación local JSON ↔ SOAP 1.1) | `ADMIN`, `EMPLEADO` |
| **Notificaciones** | `GET /api/notificaciones`, `GET /api/notificaciones/{id}` | Autenticado (`CLIENTE` acotado a su `idCliente`) |
| **Registro UDDI (ESB)** | `GET /api/registro/servicios/**` · `POST/PUT /api/registro/servicios/**` | `GET` público · Escritura `ADMIN` (o `X-Service-Key`) |
| **Monitoreo** | `GET /api/monitoreo/estado`, `GET /api/monitoreo/historial` | `ADMIN`, `EMPLEADO` |
| **Auditoría (ESB)** | `GET /api/auditoria`, `GET /api/auditoria/resumen` | `ADMIN`, `EMPLEADO` |
| **Salud** | `GET /actuator/health` | Público |

- Las rutas internas servicio-a-servicio (`/internal/**`) exigen `X-Service-Key` y **nunca** se enrutan a través del Gateway.
- Los 6 servicios REST de dominio exponen `/v3/api-docs` y `/swagger-ui/index.html` (`GET` público) en sus puertos directos (`8081`–`8086`), sin exponerlos en el borde `:8090`.

## Seguridad y defensa en profundidad

- **Zero Trust JWT:** el Gateway valida firma HS256, `iss` y `exp` en el borde y **cada microservicio vuelve a validar el JWT** de forma independiente.
- **Autorización a nivel de objeto (BOLA / Ownership):** las operaciones de `CLIENTE` verifican coincidencia estricta con el claim `idCliente` del token (`403` ante acceso cruzado).
- **Minimización PCI:** `techretail-pedido` y `techretail-pago` rechazan almacenar PAN/CVV completos; solo persisten los últimos 4 dígitos (`ultimos4`) y la referencia de operación.
- **Endurecimiento HTTP/XML:** parsers SOAP con bloqueo explícito de DTD/XXE, reescritura de cabeceras `Location` internas (`LocationRewriteFilter`), `Cross-Origin-Resource-Policy: same-origin` en respuestas normales y de error, rechazo de bytes nulos (`0x00`) y supresión de `UserDetailsServiceAutoConfiguration`.

## Documentación del repositorio (`docs/`)

- [**`docs/Informe_Final_TechRetail_SOA.md`**](docs/Informe_Final_TechRetail_SOA.md) — Informe académico final (Semana 18).
- [**`docs/presentacion_final.md`**](docs/presentacion_final.md) — Presentación ejecutiva final en formato Marp (`16:9`).
- [**`docs/contratos/contratos-p1.md`**](docs/contratos/contratos-p1.md) — Contratos congelados (`v5`) de APIs REST, rutas internas, SOAP, eventos RabbitMQ y UDDI.
- [**`docs/postman_collection/techretail-final.json`**](docs/postman_collection/techretail-final.json) — Colección Postman/Newman E2E final (91 ítems, 179 aserciones).
- [**`docs/wsdl/facturacion.wsdl`**](docs/wsdl/facturacion.wsdl) — Contrato WSDL 1.1 capturado del servicio de facturación electrónica.
- [**`docs/zap/openapi-gateway.yaml`**](docs/zap/openapi-gateway.yaml) y [**`docs/zap/reports/zap-report.md`**](docs/zap/reports/zap-report.md) — Especificación OpenAPI 3.0.3 del borde y reportes reales del escaneo OWASP ZAP.
- [**`docs/diagramas/`**](docs/diagramas/) — Fuentes Mermaid (`.mmd`) y renders PNG de alta resolución de arquitectura y procesos BPM/SOA.
- [**`docs/Guia_Proyecto.md`**](docs/Guia_Proyecto.md) y [**`docs/Documento_Tecnico.md`**](docs/Documento_Tecnico.md) — Guía para desarrolladores y referencia técnica detallada.
- [`docs/Avance3_TechRetail_SOA.md`](docs/Avance3_TechRetail_SOA.md), [`docs/Avance2_TechRetail_SOA.md`](docs/Avance2_TechRetail_SOA.md) y [`docs/PLAN_PROYECTO_SOA.md`](docs/PLAN_PROYECTO_SOA.md) — Entregables históricos de avances previos del curso.
