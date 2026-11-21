# TechRetail SOA — Proyecto final (P1–P7)

Objetivo: cerrar el proyecto final de Arquitectura Orientada al Servicio sobre los 10 módulos independientes de TechRetail, manteniendo la suite 100 % ejecutable sin Docker y sin romper lo ya entregado en los Avances 1–3.

- Rama de trabajo: `feature/proyecto-final` (se crea recién al aprobar el commit de P1; hoy `main` está limpio).
- Estrategia de entrega: fases P1 → P7, con commits por unidad de trabajo y PR encadenados si el diff supera ~400 líneas.
- Runner único: `.\scripts\test-all.ps1` (Maven Wrapper por módulo, perfil `test`, H2 en memoria, sin Docker).
- Regla de esta sesión: ejecutar solo P1, no hacer commits y detenerse para revisión humana.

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
