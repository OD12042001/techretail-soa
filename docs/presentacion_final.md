---
marp: true
theme: default
paginate: true
size: 16:9
header: 'TechRetail S.A. — Arquitectura Orientada al Servicio (100000SI84)'
footer: 'Entrega Final (Semana 18) · Grupo 1 · Noviembre 2026'
style: |
  section {
    font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
    font-size: 20px;
    padding: 38px 52px;
    color: #1e293b;
  }
  h1 {
    color: #0f172a;
    font-size: 1.7em;
    margin-bottom: 0.25em;
  }
  h2 {
    color: #1d4ed8;
    font-size: 1.28em;
    border-bottom: 2px solid #dbeafe;
    padding-bottom: 5px;
    margin-bottom: 0.4em;
  }
  table {
    font-size: 0.78em;
    width: 100%;
  }
  th {
    background-color: #1e3a8a;
    color: #ffffff;
  }
  code {
    background-color: #f1f5f9;
    color: #0f172a;
    padding: 2px 5px;
    border-radius: 4px;
  }
  blockquote {
    background: #eff6ff;
    border-left: 4px solid #2563eb;
    padding: 7px 14px;
    font-size: 0.88em;
    margin-top: 0.4em;
  }
---

# Implementación de una Arquitectura SOA para TechRetail S.A.
## Proyecto Final (Semana 18) — Entrega Integral y Validación E2E

- **Curso:** Arquitectura Orientada al Servicio (`100000SI84`) — 2026 Ciclo 2
- **Docente:** Calderón Chuquillanqui, Anthony Vidal
- **Equipo:** Grupo 1 — *[COMPLETAR: Apellidos, Nombres]*
- **Stack real:** Java 21 · Spring Boot 4.1.1 · Spring Cloud 2025.1.3 · PostgreSQL 16 · RabbitMQ · Spring-WS · Jaeger
- **Hitos verificados:** **10/10** servicios activos · **321** tests unitarios/integración · **179** aserciones Newman · **0** alertas ZAP

---

## 1. Problemática As-Is vs. Arquitectura To-Be

![h:390 center](diagramas/as-is-vs-to-be.png)

- **As-Is:** monolito acoplado, stock en hojas de cálculo, sin autenticación centralizada ni soporte SOAP SUNAT.
- **To-Be:** **10 módulos autónomos**, *Database per Service* (`:5433`), ESB mediador JSON↔SOAP, UDDI y eventos RabbitMQ.

---

## 2. Arquitectura Final de Componentes y 4 Capas SOA

![h:390 center](diagramas/orquestacion-componentes.png)

- **Capas SOA:** Presentación → Integración ESB (`techretail-gateway :8090`) → Servicios de Negocio/Utilidad → Datos (10 BDs).
- **Aislamiento estricto (D1):** sin librería común ni `JOIN` entre bases; esquemas gobernados por **Flyway** (`ddl-auto=validate`).

---

## 3. Inventario de los 10 Microservicios Implementados

| Módulo | Rol SOA | Puerto | Base de datos | Capacidad clave implementada |
|---|---|---:|---|---|
| `techretail-cliente` | Entidad | `8081` | `db_cliente` | CRUD, unicidad DNI/email (`409`), *ownership* `idCliente` y ruta interna |
| `techretail-producto` | Entidad | `8082` | `db_producto` | Catálogo público `GET`, escritura `ADMIN`, rechazo `0x00` y `CORP` |
| `techretail-pedido` | Proceso | `8083` | `db_pedido` | Orquestador Saga (Feign + SOAP), IGV incluido, compensaciones y devolución |
| `techretail-pago` | Tarea | `8084` | `db_pago` | Simulador determinista sin PAN/CVV (`ultimos4`), `Idempotency-Key` y AMQP |
| `techretail-inventario` | Entidad | `8085` | `db_inventario` | Reserva condicional atómica por tienda, confirmar/liberar y `stock.bajo` |
| `techretail-notificacion` | Utilidad | `8086` | `db_notificacion` | Consumidor RabbitMQ + `techretail.dlq`, idempotencia `evento_id` y API REST |
| `techretail-facturacion-sunat` | Tarea | `8087` | `db_facturacion` | **SOAP 1.1 Contract-First** (`facturacion.xsd`/WSDL), JAXB `3.1.0`, mock SUNAT |
| `techretail-autenticacion` | Utilidad | `8088` | `db_autenticacion` | Login/registro BCrypt, JWT HS256 (`idCliente`) y `/api/usuarios` (`ADMIN`) |
| `techretail-monitoreo` | Utilidad | `8089` | `db_monitoreo` | Sondas `/actuator/health` cada 30 s hacia los otros 9 servicios |
| `techretail-gateway` | ESB / BUS | `8090` | `db_esb` | Enrutamiento, JWT, auditoría asíncrona, UDDI y fachada JSON↔SOAP |

---

## 4. Decisiones Arquitectónicas Clave (D1–D14)

- **Seguridad interna vs. externa (D3, D5, D13):** clientes humanos usan `Bearer JWT` con claim `idCliente`; llamadas servicio-a-servicio usan `/internal/**` con `X-Service-Key` en tiempo constante (nunca enrutadas desde el BUS).
- **Integridad económica y PCI (D4, D6):** `techretail-pedido` calcula precios oficiales con IGV incluido (`subtotal = total / 1.18`); ni Pedido ni Pago persisten jamás el número completo de tarjeta ni el CVV.
- **Consistencia distribuida (D7, D8, D9):** actualización condicional SQL contra sobreventa en Inventario, reintentos acotados hacia `techretail.dlq` en RabbitMQ y correlación `idPedido` en Facturación SOAP.
- **Gobierno y contratos (D10, D14):** contratos congelados evolucionados `v1 → v5`, catálogo UDDI vivo en `db_esb` y Swagger `GET` directo en servicios REST sin exponerlo en el borde `:8090`.

---

## 5. Proceso 1: Saga de Compra Online y Compensaciones

![bg right:36% contain](diagramas/proceso-compra.png)

**Ejecución en 1 paso (`POST /api/pedidos`):**
1. Valida cliente `ACTIVO` y productos disponibles (`OpenFeign`).
2. Calcula `total`, `subtotal` e `igv` en servidor (`D4`).
3. Reserva stock atómico: si falta stock → **`409 STOCK_INSUFICIENTE`** y pedido `CANCELADO` sin reservas huérfanas.
4. Procesa cobro idempotente: si rechaza o falla → **compensa liberando reserva** y marca **`PAGO_RECHAZADO`**.
5. Confirma stock y emite factura SOAP: si falla SOAP/SUNAT → conserva cobro/stock y marca **`FACTURACION_PENDIENTE`**.
6. Camino feliz → **`FACTURADO`** + evento `pedido.confirmado`.

---

## 6. Secuencia Extremo a Extremo en el ESB

![h:400 center](diagramas/secuencia-esb-completa.png)

- Trazabilidad unificada desde el borde `:8090` hasta PostgreSQL y RabbitMQ propagando cabeceras W3C `traceparent`.

---

## 7. Procesos 2 y 3: Devolución Controlada y Alertas de Stock Bajo

![bg right:46% contain](diagramas/proceso-devolucion.png)

- **Proceso 2 — Postventa (`POST /api/pedidos/{id}/devolucion`):**
  - Valida propiedad (`CLIENTE` dueño o `ADMIN`/`EMPLEADO`).
  - Solo transiciona desde `FACTURADO → DEVUELTO` (`200` idempotente; otros estados responden `409`).
- **Proceso 3 — Alerta B2B (`stock.bajo`):**
  - Cuando `stockDisponible <= stockMinimo`, `techretail-inventario` persiste alerta `PENDIENTE` sin duplicados y publica `stock.bajo` hacia `techretail.alertas` → `techretail-notificacion`.

---

## 8. Interoperabilidad SOAP Contract-First, Mediación y UDDI

- **SOAP Contract-First (`techretail-facturacion-sunat :8087`):**
  - Esquema `facturacion.xsd` → clases Jakarta vía `jaxb2-maven-plugin 3.1.0` y WSDL publicado en `/ws/facturacion.wsdl`.
  - Validación estricta con `SOAP-ENV:Client` Fault (`<fac:detalle>`) y seguridad dual (`ADMIN`/`EMPLEADO` o `X-Service-Key`).
- **Mediador ESB JSON ↔ XML (`POST /api/facturacion/boletas` en `:8090`):**
  - Recibe JSON, construye sobre SOAP 1.1 con `X-Service-Key`, parsea respuesta XML con protección **anti-XXE** (`disallow-doctype-decl=true`) y traduce Faults a HTTP `400`/`502`.
- **Registro UDDI (`db_esb.servicios_registro` sobre `JdbcTemplate`):**
  - *Find* público (`GET /api/registro/servicios` y `/{nombre}` con seed de los 10 servicios) y *Publish* protegido (`POST`/`PUT` con `ADMIN` o `X-Service-Key`, URL validada y duplicado → `409`).

---

## 9. Backbone Asíncrono RabbitMQ, DLQ e Idempotencia

![bg right:35% contain](diagramas/proceso-stock-bajo.png)

- **Exchange topic durable:** `techretail.eventos` con sobre estándar `{eventId, tipo, version, timestamp, payload}` y mensajes `PERSISTENT`.
- **Desacoplamiento de clases (Jackson 3):** `JacksonJsonMessageConverter` con `TypePrecedence.INFERRED` evita acoplamiento de paquetes entre productor y consumidor.
- **Resiliencia y DLQ real:** colas `techretail.notificaciones` y `techretail.alertas` enlazadas a `techretail.eventos.dlx → techretail.dlq` con `default-requeue-rejected=false` y `retry.max-retries=2`.
- **Idempotencia:** índice único `ux_notificaciones_evento_id` ignora reentregas sin excepción.

---

## 10. Seguridad Zero Trust y Observabilidad Distribuida

- **Seguridad en profundidad:**
  - Validación JWT HS256 independiente en los 10 servicios (*Zero Trust*) + política *fail-closed* ante tokens inválidos.
  - Cabeceras `Cross-Origin-Resource-Policy: same-origin`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cache-Control: no-store`.
  - `LocationRewriteFilter` en el Gateway: reescribe orígenes internos (`:8082`) a `:8090` sin filtrar topología interna.
  - Exclusión de `UserDetailsServiceAutoConfiguration` en las 10 aplicaciones stateless.
- **Observabilidad 360°:**
  - **Jaeger (`:16686`):** **10/10 servicios** reportando trazas distribuidas OpenTelemetry en vivo.
  - **Auditoría y salud:** `db_esb.auditoria_logs` asíncrona + sondas cada 30 s en `techretail-monitoreo` + logs rotados.

---

## 11. Validación Automatizada: 321 Tests + 179 Aserciones Newman

| Suite de verificación | Cobertura ejecutada | Resultado real |
|---|---|---|
| **Pruebas Maven Surefire (`.\scripts\test-all.ps1`)** | 10 módulos independientes con Flyway real sobre H2 (sin Docker) | **321 tests · 0 fallos · 0 errores** (`10/10 OK`) |
| **Gateway + Auth + Producto + Monitoreo** | Seguridad, UDDI, fachada SOAP, `Location`, auditoría y catálogo | `40 + 40 + 40 + 25 = 145` tests en verde |
| **Pedido + Pago + Inventario + Notif. + Cliente + SOAP** | Saga, compensaciones, concurrencia, DLQ, SOAP Faults y *ownership* | `27 + 35 + 29 + 31 + 27 + 27 = 176` tests en verde |
| **Corrida E2E en vivo con Newman (`techretail-final.json`)** | `92` peticiones HTTP, `91` scripts sobre Docker + 10 JARs (`28.8 s`, media `79 ms`) | **179 aserciones · 0 fallos** (`100 % OK`) |

---

## 12. Seguridad Dinámica OWASP ZAP: Avance 3 vs. Entrega Final

| Métrica de escaneo activo (`zap-api-scan.py` v2.17.0) | Avance 3 (Sem. 15) | Entrega Final (Sem. 18) | Resultado |
|---|---:|---:|---|
| Superficie analizada en `:8090` | `12` ops / `50` URLs | **`44` URLs imp. / `133` URLs (`219` endpoints)** | **+338 %** de cobertura |
| Resumen de reglas activas/pasivas CLI | Con alertas Low | **`PASS: 120` \| `FAIL: 0` \| `WARN: 0`** | `exit code 0` |
| Alertas **High** / **Medium** | `0` / `0` | **`0` / `0`** | Sin brechas críticas/medias |
| Alertas **Low** (`500` duplicados + falta de `CORP`) | `2` | **`0`** | **100 % remediadas** |
| Observaciones **Informational** (`zap-report.md`) | `2` | **`3` informativas esperadas** (`4xx`, `no-store`, WSDL) | Diseño defensivo validado |

> Reportes completos verificables en `docs/zap/reports/zap-report.{html,md,json,pdf}`.

---

## 13. Cobertura del Sílabo y Conclusiones

- **100 % del sílabo cubierto (Unidades 1, 2 y 3):** principios SOA, arquitectura en 4 capas, *Database per Service*, REST + SOAP Contract-First, mediación ESB JSON↔XML, registro UDDI (`publish/find/bind`), eventos RabbitMQ + DLQ y 3 procesos BPM/SOA.
- **Consistencia resiliente comprobada:** la Saga en `techretail-pedido` junto con reservas atómicas e idempotencia preserva la integridad del stock y de los pagos ante cualquier fallo parcial.
- **Calidad de grado productivo:** automatización integral de ciclo de vida (`start-all.ps1`, `stop-all.ps1`, `test-all.ps1`), observabilidad distribuida en los 10 microservicios y endurecimiento verificado con cero alertas de riesgo en OWASP ZAP.
