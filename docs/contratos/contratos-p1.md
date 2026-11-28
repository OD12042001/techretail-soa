# Contratos congelados — Fase P1 (v5, con P2–P6 aplicadas)

Este documento fija los contratos que las fases P2–P7 deben respetar. Cualquier cambio de forma, nombre de campo, código de estado o semántica requiere una decisión explícita y una nueva versión de este archivo.

> **v2 (P2):** Cliente e Inventario se alinean con las migraciones V1 y el Avance2 (`nombres`, `tipoDocumento`, `numeroDocumento`, `ciudad`, `idTienda`). Se documentan `idCliente` en el JWT, la gestión de usuarios/roles y el contrato real de reservas.
>
> **v3 (P3–P4):** Se incorporan las precisiones de Pago (idempotencia, consulta por pedido y rutas internas) y Facturación SOAP (`X-Service-Key` dual en `/ws/**`), el sobre común de eventos RabbitMQ `{eventId, tipo, version, timestamp, payload}` con `TypePrecedence.INFERRED`, la topología con DLX/DLQ (`techretail.dlq`) + reintentos acotados sin reencolado infinito, y el contrato REST e idempotencia de `techretail-notificacion`.
>
> **v4 (P5):** Se cierra el contrato definitivo de `techretail-pedido` (saga síncrona en un solo paso, cálculo con IGV incluido, compensaciones, correlación de referencias, devolución a `DEVUELTO` y actualización administrativa de estado) y se incorpora `POST /internal/pagos` en `techretail-pago`.
>
> **v5 (P6):** Se cierran el catálogo UDDI sobre `JdbcTemplate` en el Gateway (`GET /api/registro/servicios`, `GET /api/registro/servicios/{nombre}`, `POST` y `PUT` protegidos por `ADMIN` o `X-Service-Key` con seed determinista de los 10 servicios), la fachada REST JSON ↔ SOAP XML (`POST /api/facturacion/boletas`), la reescritura del header `Location` en respuestas proxeadas, la simetría de `PUT /api/pedidos/*/estado` y la apertura pública `GET` de Swagger/OpenAPI en los 6 servicios REST con `springdoc`.

## Convenciones comunes

- Transporte HTTP/JSON en UTF-8. `Content-Type: application/json`.
- Fechas y horas en ISO-8601 (`2026-11-21T15:30:00-05:00`).
- Montos en `decimal(12,2)` con dos decimales y redondeo `HALF_UP`.
- Autenticación de borde: `Authorization: Bearer <JWT>`.
- Errores de negocio y de seguridad con el mismo cuerpo:

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "Conflicto de datos: la operacion viola una restriccion"
}
```

- El sobre efectivo de P1/P2 tiene exactamente `status`, `error` y `message`; los rechazos de seguridad añaden `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cross-Origin-Resource-Policy: same-origin`.

- Códigos usados: `400` petición inválida, `401` no autenticado, `403` rol insuficiente, `404` no encontrado, `409` conflicto de estado o integridad, `422` regla de negocio incumplida cuando no sea conflicto, `500` fallo no controlado.
- Nunca se devuelve el detalle técnico de una excepción, un token, un PAN ni un CVV.

## JWT

Claims emitidos por `techretail-autenticacion`:

```json
{
  "sub": "maria.fernandez@email.com",
  "rol": "CLIENTE",
  "idUsuario": 8,
  "idCliente": 42,
  "iss": "techretail-auth",
  "iat": 1763750000,
  "exp": 1763753600
}
```

- `rol` ∈ `ADMIN | EMPLEADO | CLIENTE`.
- `idCliente` es opcional: se emite solo cuando la cuenta tiene un cliente de negocio asociado (D5). Un ADMIN/EMPLEADO no lo lleva; un CLIENTE sin vínculo tampoco.
- Todos los servicios validan firma HS256, `iss`, `exp` y rol. Un token inválido en una ruta pública también devuelve `401` (fail-closed).

## Cabecera interna

Las rutas `/internal/**` no se enrutan desde el gateway y exigen:

```http
X-Service-Key: <INTERNAL_SERVICE_KEY>
```

- Sin la cabecera o con un valor distinto: `401`.
- El valor por defecto de desarrollo es `techretail-internal-dev-key`; en producción se inyecta por variable de entorno.
- El JWT de un CLIENTE no se reutiliza para llamadas internas.

## Cliente

Contrato alineado con la V1 de `db_cliente` y el Avance2. `nombres`, `tipoDocumento` y `numeroDocumento` son obligatorios; `numeroDocumento` y `email` son únicos.

### `POST /api/clientes` — ADMIN, EMPLEADO

```json
{
  "nombres": "Maria Fernandez",
  "tipoDocumento": "DNI",
  "numeroDocumento": "70123456",
  "email": "maria.fernandez@email.com",
  "telefono": "+51987654321",
  "direccion": "Av. Siempre Viva 742, Lima",
  "ciudad": "Lima"
}
```

Respuesta `201`:

```json
{
  "idCliente": 42,
  "nombres": "Maria Fernandez",
  "tipoDocumento": "DNI",
  "numeroDocumento": "70123456",
  "email": "maria.fernandez@email.com",
  "telefono": "+51987654321",
  "direccion": "Av. Siempre Viva 742, Lima",
  "ciudad": "Lima",
  "estado": "ACTIVO",
  "fechaRegistro": "2026-11-21T15:30:00"
}
```

- `tipoDocumento` ∈ `DNI | RUC | CE` (se normaliza a mayúsculas).
- `email` se normaliza a minúsculas; duplicado → `409`.
- `numeroDocumento` duplicado → `409`.
- `estado` es opcional en el alta (`ACTIVO` por defecto).
- `GET /api/clientes/{id}`: ADMIN/EMPLEADO o el propio CLIENTE comparando el claim `idCliente`. Un CLIENTE sin claim o con otro id → `403`; sin token → `401`.
- `GET /api/clientes`: ADMIN/EMPLEADO.
- `PUT /api/clientes/{id}`: ADMIN/EMPLEADO; actualiza los mismos campos y permite `estado=INACTIVO` como baja lógica (la fila no se borra).
- `GET /internal/clientes/{id}`: lectura servicio-a-servicio con `X-Service-Key`; el gateway no enruta `/internal/**`.

## Usuarios y roles (D13)

### `GET /api/usuarios` — ADMIN

Lista las cuentas sin exponer el hash de la contraseña:

```json
[
  {
    "idUsuario": 8,
    "usuario": "maria.fernandez@email.com",
    "nombre": "Maria Fernandez",
    "rol": "CLIENTE",
    "estado": "ACTIVO",
    "idCliente": 42
  }
]
```

### `PUT /api/usuarios/{id}/rol` — ADMIN

```json
{ "rol": "EMPLEADO" }
```

- `rol` ∈ `ADMIN | EMPLEADO | CLIENTE` (se normaliza sin distinguir mayúsculas ni el prefijo `ROLE_`).
- Rol fuera del catálogo → `400`; usuario inexistente → `404`; sin token → `401`; rol insuficiente → `403`.
- La regla se aplica tanto en `techretail-autenticacion` como en el gateway; nunca vive bajo el prefijo público `/api/auth/**`.

## Pedido

### `POST /api/pedidos` — autenticado (saga completa en 1 paso)

```json
{
  "items": [
    { "idProducto": 10, "idTienda": 1, "cantidad": 2 },
    { "idProducto": 15, "cantidad": 1 }
  ],
  "metodoPago": "TARJETA",
  "ruc": "20555666770",
  "numeroTarjeta": "4111111111110000",
  "marca": "VISA",
  "cuotas": 1
}
```

- **Identidad y propiedad (D5):** para `CLIENTE`, `idCliente` se toma estrictamente del claim JWT `idCliente` (sin claim → `403`; enviar un `idCliente` ajeno → `403`). Para `ADMIN`/`EMPLEADO`, `idCliente` es obligatorio en el cuerpo (`400` si se omite).
- **`idTienda` opcional:** si un ítem omite `idTienda`, se asume la tienda por defecto `1`.
- **Datos de tarjeta (D6):** se aceptan en la raíz (`numeroTarjeta`, `marca`, `cuotas`, `titular`, `vencimiento`, `cvv`) o agrupados en `"pago": { ... }`. `titular` usa el nombre del cliente si no se envía; `vencimiento` (`12/29`) y `cvv` (`123`) tienen valores por defecto de simulación si se omiten. **Nunca** se persisten ni se devuelven `numeroTarjeta`, `cvv` ni `titular` en `db_pedido`.
- **Cálculo oficial con IGV incluido (D4):** el servidor consulta `GET /api/productos/{id}` y calcula:
  - `total = Σ(precioUnitario × cantidad)`
  - `subtotal` (`baseImponible`) `= total / 1.18` (2 decimales, `HALF_UP`)
  - `igv = total − subtotal`
- **Secuencia de la saga y compensaciones (D2, D3, D9):**
  1. Valida cliente existente (`404` si no existe) y `ACTIVO` (`409` si `INACTIVO`) vía `GET /internal/clientes/{id}`.
  2. Valida productos existentes (`404`) y disponibles (`409 PRODUCTO_NO_DISPONIBLE`) vía `GET /api/productos/{id}`.
  3. Persiste el pedido en `PENDIENTE` y reserva stock vía `POST /internal/inventario/reservas`. Si no hay stock, marca el intento como `CANCELADO` y devuelve **`409`** con `STOCK_INSUFICIENTE` sin dejar reservas huérfanas.
  4. Procesa el cobro vía `POST /internal/pagos` (`X-Service-Key` + `Idempotency-Key`). Si el pago resulta `RECHAZADO` o falla la llamada, **compensa liberando la reserva** (`POST /internal/inventario/reservas/{id}/liberar`) y persiste el pedido en `PAGO_RECHAZADO`.
  5. Confirma el stock reservado (`POST /internal/inventario/reservas/{id}/confirmar`).
  6. Resuelve el RUC de 11 dígitos (`ruc` explícito del pedido → `cliente.numeroDocumento` cuando `tipoDocumento == RUC` → RUC genérico configurable `techretail.pedido.ruc-generico=20000000000` para clientes `DNI`/`CE`, terminado en `0` para que el mock SUNAT de `S29` emita `EMITIDA` y no `RECHAZADA`) e invoca `POST /ws/facturacion` con `X-Service-Key`. Si falla SOAP o SUNAT rechaza el comprobante, **no** se revierte pago ni stock y el pedido queda en `FACTURACION_PENDIENTE`.
  7. En camino feliz (`EMITIDA`), guarda `numeroFactura`, marca `FACTURADO` y publica `pedido.confirmado` (`{idPedido, idCliente, total, estado}`).
- **Idempotencia:** cabecera opcional `Idempotency-Key`; repetirla para el mismo cliente devuelve el pedido existente con `200` sin reejecutar la saga (`409` si pertenece a otro cliente).
- Respuesta `201` (`200` en replay idempotente):

```json
{
  "id": 1001,
  "idCliente": 42,
  "idTienda": 1,
  "estado": "FACTURADO",
  "metodoPago": "TARJETA",
  "items": [
    {
      "idProducto": 10,
      "idTienda": 1,
      "nombre": "Laptop Pro",
      "cantidad": 2,
      "precioUnitario": 3500.00,
      "subtotal": 7000.00
    }
  ],
  "subtotal": 5932.20,
  "baseImponible": 5932.20,
  "igv": 1067.80,
  "total": 7000.00,
  "idReserva": 9001,
  "idPago": 501,
  "referenciaPago": "PAGO-501",
  "ultimos4": "0000",
  "rucFacturacion": "20000000000",
  "numeroFactura": "F001-00000001",
  "motivoEstado": null,
  "fechaCreacion": "2026-11-23T23:20:00"
}
```

- **Catálogo de estados:** `PENDIENTE`, `CONFIRMADO`, `PAGADO`, `PAGO_RECHAZADO`, `FACTURACION_PENDIENTE`, `FACTURADO`, `CANCELADO`, `DEVUELTO`.
- `GET /api/pedidos`: `CLIENTE` ve solo los suyos (`idCliente`); `ADMIN`/`EMPLEADO` ven todos.
- `GET /api/pedidos/{id}`: dueño o `ADMIN`/`EMPLEADO` (`403` ajeno; `404` inexistente).
- `POST /api/pedidos/{id}/devolucion` (Proceso 2 mínimo, D11): dueño o `ADMIN`/`EMPLEADO`, cuerpo opcional `{"motivo": "..."}`. Transiciona de `FACTURADO` → `DEVUELTO` (`200`, idempotente si ya está `DEVUELTO`; cualquier otro estado → `409`).
- `PUT /api/pedidos/{id}/estado`: exclusivo `ADMIN`/`EMPLEADO` (`CLIENTE` → `403`), cuerpo `{"estado": "...", "motivo": "...", "numeroFactura": "..."}` validado contra el catálogo (`400` si el estado no existe).

## Pago

### `POST /api/pagos` — ADMIN, CLIENTE

```json
{
  "idPedido": 1001,
  "monto": 7000.00,
  "metodo": "TARJETA",
  "numeroTarjeta": "4111111111110000",
  "titular": "MARIA FERNANDEZ",
  "vencimiento": "12/29",
  "cvv": "123"
}
```

Respuesta `201`:

```json
{
  "id": 501,
  "idPedido": 1001,
  "estado": "APROBADO",
  "monto": 7000.00,
  "referencia": "PAGO-501",
  "ultimos4": "0000",
  "fechaPago": "2026-11-21T15:31:00"
}
```

- Regla determinística del simulador: tarjeta terminada en `0000` → `APROBADO`; terminada en `0001` → `RECHAZADO`; cualquier otra → `APROBADO`.
- `numeroTarjeta`, `cvv` y `titular` nunca se persisten ni se devuelven. Solo se guarda `ultimos4`.
- `GET /api/pagos/{id}`: dueño o ADMIN.
- Cuando la compra pasa por la saga de Pedido, un pago `RECHAZADO` libera la reserva de stock y deja el pedido en `PAGO_RECHAZADO`.

**Precisión P3 y P5 (implementado).**

- **Idempotencia.** La clave es la cabecera opcional `Idempotency-Key`; si no viene, se usa `PEDIDO-<idPedido>`. Repetir la clave con el mismo `idPedido` y el mismo `monto` devuelve el pago ya registrado con **`200`** y el mismo cuerpo (no vuelve a cobrar). La misma clave con otro pedido u otro monto → **`409`**. Además, un pedido nunca acumula dos pagos `APROBADO`: un segundo intento que aprobaría devuelve el aprobado existente con `200`. Un pago `RECHAZADO` sí admite un nuevo intento enviando otra clave.
- **Consulta por pedido.** `GET /api/pagos/pedido/{idPedido}` devuelve la **lista** de intentos del pedido, del más antiguo al más nuevo (`200`), o `404` si no hay ninguno. Misma regla de propiedad que `GET /api/pagos/{id}`: dueño o `ADMIN`; otro cliente → `403`.
- **Rutas internas (D3).** `POST /internal/pagos`, `GET /internal/pagos/{id}` y `GET /internal/pagos/pedido/{idPedido}` exigen `X-Service-Key` y no aplican el claim `idCliente`. `POST /internal/pagos` acepta además `"idCliente"` opcional en el cuerpo y la cabecera `Idempotency-Key` para preservar la propiedad del pago y la correlación de `pago.aprobado` cuando invoca `techretail-pedido`. El gateway no enruta `/internal/**`.
- **Roles.** `POST /api/pagos` exige `ADMIN` o `CLIENTE`; un `CLIENTE` sin claim `idCliente` recibe `403` (no puede tener pagos propios). `EMPLEADO` → `403`.
- **Evento.** `pago.aprobado` se publica detrás de `PagoAprobadoPublisher`; desde P4 la implementación es `RabbitPagoAprobadoPublisher` (exchange `techretail.eventos`, routing key `pago.aprobado`).

## Inventario

Contrato alineado con la V1 de `db_inventario` y el Avance2: `idTienda` forma parte de la ruta y de los cuerpos. El modelo de stock es `stock` físico, `stockReservado` acumulado y `stockDisponible = stock - stockReservado`.

### `POST /api/inventario` — ADMIN, EMPLEADO

```json
{ "idProducto": 10, "idTienda": 1, "stock": 25, "stockMinimo": 5 }
```

- Duplicado `(idProducto, idTienda)` → `409`.

### `GET /api/inventario/{idProducto}/{idTienda}` — ADMIN, EMPLEADO

```json
{
  "idProducto": 10,
  "idTienda": 1,
  "stock": 25,
  "stockReservado": 3,
  "stockDisponible": 22,
  "stockMinimo": 5
}
```

### `PUT /api/inventario/{idProducto}/{idTienda}` — ADMIN, EMPLEADO

```json
{ "stock": 30, "stockMinimo": 5 }
```

- `stock` no puede quedar por debajo de `stockReservado`; si se intenta → `409` con `STOCK_INSUFICIENTE`.

### `GET /api/inventario/alertas` — ADMIN, EMPLEADO

Lista las alertas de stock bajo (más recientes primero). Una alerta `PENDIENTE` por producto/tienda; no se duplican pendientes.

### `POST /internal/inventario/reservas` — servicio

```json
{
  "idPedido": 1001,
  "items": [
    { "idProducto": 10, "idTienda": 1, "cantidad": 2 },
    { "idProducto": 15, "idTienda": 1, "cantidad": 1 }
  ]
}
```

Respuesta `201`:

```json
{
  "idReserva": 9001,
  "idPedido": 1001,
  "estado": "RESERVADO",
  "items": [
    { "idProducto": 10, "idTienda": 1, "cantidad": 2 },
    { "idProducto": 15, "idTienda": 1, "cantidad": 1 }
  ],
  "fechaReserva": "2026-11-21T15:30:10"
}
```

- La reserva es atómica: update condicional `stock_reservado = stock_reservado + cantidad` con la guarda `stock - stock_reservado >= cantidad`. Si un item falla, se revierte la transacción completa.
- Stock insuficiente → `409` con `message` que contiene `STOCK_INSUFICIENTE` y enumera los productos afectados.
- `POST /internal/inventario/reservas/{id}/confirmar` → `200`, estado `CONFIRMADO`; descuenta `stock` y `stockReservado`.
- `POST /internal/inventario/reservas/{id}/liberar` → `200`, estado `LIBERADO`; devuelve solo `stockReservado`.
- Confirmar/liberar dos veces es idempotente; confirmar una reserva liberada (o liberar una confirmada) → `409`; reserva inexistente → `404`.
- Cuando `stockDisponible <= stockMinimo` se persiste una alerta `PENDIENTE` y se publica `stock.bajo` mediante `StockBajoPublisher`; desde P4 la implementación es `RabbitStockBajoPublisher` (exchange `techretail.eventos`, routing key `stock.bajo`).

## Eventos RabbitMQ

**Contrato v3 (implementado en P4).** Reemplaza al sobre v2 `{eventoId, tipo, ocurridoEn, idPedido, idCliente, datos}`.

- Exchange: `techretail.eventos` (topic, durable). Mensajes persistentes (`deliveryMode=PERSISTENT`) con `content-type: application/json`.
- Sobre común:

```json
{
  "eventId": "6f1c2b8e-6f5e-4f2b-9f0e-2b6c8a1d4e77",
  "tipo": "pedido.confirmado",
  "version": 1,
  "timestamp": "2026-11-23T15:30:00-05:00",
  "payload": { }
}
```

- `eventId`: UUID generado por el productor; es la clave de idempotencia del consumidor.
- `tipo`: routing key del evento.
- `version`: entero; empieza en `1`.
- `timestamp`: ISO-8601 con offset.
- `payload`: objeto propio del evento. La conversión es explícita con `JacksonJsonMessageConverter` (Jackson 3) y `DefaultJacksonJavaTypeMapper` con `TypePrecedence.INFERRED`: cada servicio tiene sus propias clases y el consumidor usa el tipo inferido de la firma del listener, sin acoplarse al nombre de clase del productor. El sobre no depende de headers de tipo para deserializar.

### Eventos implementados en P4

| Routing key | Productor | Payload |
| --- | --- | --- |
| `pedido.confirmado` | `techretail-pedido` (`RabbitPedidoConfirmadoPublisher`) | `{idPedido, idCliente, total, estado}` |
| `pago.aprobado` | `techretail-pago` (`RabbitPagoAprobadoPublisher`) | `{idPago, idPedido, monto, referencia, idCliente}` |
| `stock.bajo` | `techretail-inventario` (`RabbitStockBajoPublisher`) | `{idProducto, idTienda, stockActual, stockMinimo}` |

- `idCliente` en `pago.aprobado` es nullable: un pago creado por `ADMIN` no tiene cliente de negocio.
- `pedido.confirmado` queda listo para que la saga de P5 lo invoque; en P4 no hay llamador de negocio.
- Las routing keys `pedido.creado`, `pedido.cancelado`, `pago.rechazado`, `inventario.*` y `factura.emitida` siguen reservadas para P5.

### Topología de consumo

- Cola durable `techretail.notificaciones`: bindings `pedido.confirmado`, `pago.aprobado`.
- Cola durable `techretail.alertas`: binding `stock.bajo`.
- Ambas colas declaran `x-dead-letter-exchange=techretail.eventos.dlx` y `x-dead-letter-routing-key=techretail.dlq`. La DLX es directa y durable; la DLQ durable es `techretail.dlq`.
- Reintentos acotados; después de agotarlos, el mensaje termina en `techretail.dlq`.

## Notificaciones

`techretail-notificacion` consume los eventos y persiste una fila por evento en `notificaciones` (`evento_id` único, `id_cliente`, `id_pedido`, `tipo_evento`, `canal`, `mensaje`, `estado`, `fecha_envio`).

- **Idempotencia.** Si `eventId` ya existe, el evento se ignora sin excepción y sin reenvío a la DLQ.
- **Payload inválido.** Un sobre incompleto, un payload sin campos obligatorios o un `tipo` no soportado lanza una excepción y el mensaje va a la DLQ.
- **Canal y estado.** `canal=EVENTO`, `estado=ENVIADO`.

### `GET /api/notificaciones` — autenticado

- `ADMIN`/`EMPLEADO`: todas las notificaciones, más recientes primero.
- `CLIENTE`: solo las que tienen su `idCliente`; un token sin claim `idCliente` → `403`.
- Sin token → `401`.

### `GET /api/notificaciones/{id}` — autenticado

- Dueño (mismo `idCliente`) o `ADMIN`/`EMPLEADO` → `200`.
- Otro `CLIENTE` → `403`; inexistente → `404`; `{id}` no numérico → `400`.

```json
{
  "id": 12,
  "tipoEvento": "pago.aprobado",
  "canal": "EVENTO",
  "mensaje": "Pago PAGO-501 aprobado para el pedido 1001 por 7000.00.",
  "estado": "ENVIADO",
  "fechaEnvio": "2026-11-23T15:31:00",
  "idPedido": 1001
}
```

## Facturación SOAP

- WSDL directo: `http://localhost:8087/ws/facturacion?wsdl`.
- WSDL por gateway: `http://localhost:8090/ws/facturacion?wsdl`.
- Namespace: `http://techretail.com/facturacion`.

### `FacturaRequest`

```xml
<fac:FacturaRequest>
  <fac:ruc>20123456789</fac:ruc>
  <fac:monto>7000.00</fac:monto>
  <fac:descripcion>Pedido 1001</fac:descripcion>
  <fac:idPedido>1001</fac:idPedido>
</fac:FacturaRequest>
```

- `idPedido` es opcional (`minOccurs="0"`), tipo `xs:long`.
- `ruc`: 11 dígitos; `monto`: decimal positivo; `descripcion`: texto no vacío.

### `FacturaResponse`

```xml
<fac:FacturaResponse>
  <fac:numeroFactura>F001-00000123</fac:numeroFactura>
  <fac:estado>EMITIDA</fac:estado>
  <fac:fechaEmision>2026-11-21</fac:fechaEmision>
</fac:FacturaResponse>
```

- `estado` ∈ `EMITIDA | RECHAZADA`.
- El mock es determinístico: RUC terminado en `0` → `EMITIDA`; terminado en `1` → `RECHAZADA`; cualquier otro → `EMITIDA`.

**Precisión P3 (implementado).**

- **WSDL.** Se publica en `GET /ws/facturacion.wsdl` y también en `GET /ws/facturacion?wsdl` (Spring-WS resuelve el sufijo `.wsdl`; un filtro reenvía la forma con parámetro). Por el gateway queda en `http://localhost:8090/ws/facturacion?wsdl`. El WSDL no es público: exige `ADMIN`, `EMPLEADO` o `X-Service-Key`.
- **Numeración.** `numeroFactura` se deriva del id persistido con el formato `F001-########` (8 dígitos) y tiene índice único. La factura se persiste también cuando el mock responde `RECHAZADA`, para conservar el intento.
- **Correlación.** `facturas.id_pedido` es nullable y se llena con el `idPedido` opcional del request (migración `V2`).
- **SOAP Fault.** `ruc` que no sea exactamente 11 dígitos, `monto` nulo o no positivo, o `descripcion` vacía producen un fault de cliente con razón `Solicitud de factura invalida` y un `<fac:detalle>` con el campo inválido. HTTP `500`, `faultcode` `SOAP-ENV:Client`. No se persiste nada.
- **Seguridad de invocación.** `/ws/**` acepta JWT `ADMIN`/`EMPLEADO` **o** `X-Service-Key`; la clave autentica como servicio interno (`ROLE_SERVICIO`) para que Pedido pueda emitir facturas en P5 sin reutilizar el JWT de un `CLIENTE`. Sin credenciales → `401`; `CLIENTE` → `403`; clave inválida → `401`.

### Fachada REST JSON ↔ SOAP XML en el Gateway: `POST /api/facturacion/boletas` — ADMIN, EMPLEADO

Expuesta localmente en `techretail-gateway` sin colisionar con el pass-through SOAP `/ws/facturacion`. Traduce JSON → sobre SOAP 1.1 → `SERVICIO_FACTURACION_URL/ws/facturacion` (con `X-Service-Key`) → parseo DOM seguro (XXE deshabilitado) → JSON:

```json
{
  "ruc": "20123456780",
  "monto": 350.50,
  "descripcion": "Monitor 27 pulgadas",
  "idPedido": 1001
}
```

Respuesta `200`:

```json
{
  "numeroFactura": "F001-00000101",
  "estado": "EMITIDA",
  "fechaEmision": "2026-11-24",
  "ruc": "20123456780",
  "monto": 350.50,
  "idPedido": 1001
}
```

- `idPedido` es opcional; `ruc` exige 11 dígitos; `monto > 0`; `descripcion` no vacía.
- Validación de entrada o `SOAP-ENV:Client` Fault downstream → `400` (`ApiError`); indisponibilidad downstream, XML inválido o `SOAP-ENV:Server` Fault → `502` (`ApiError`); `CLIENTE` → `403`; sin token → `401`.

## Registro de servicios (UDDI-like, D10)

Atendido localmente en `techretail-gateway` sobre `db_esb.servicios_registro` (`JdbcTemplate` + migración `V2` con seed determinista de los 10 servicios del ecosistema). El enlace de enrutamiento del BUS permanece estático y explícito en `application.properties`.

### `GET /api/registro/servicios` — público

```json
[
  {
    "id": 2,
    "nombre": "techretail-producto",
    "url": "http://localhost:8082",
    "descripcion": "Catalogo de productos y categorias",
    "protocolo": "REST",
    "formato": "JSON",
    "wsdl": null,
    "version": "1.0",
    "estado": "ACTIVO",
    "fechaRegistro": "2026-11-24T08:00:00"
  }
]
```

### `GET /api/registro/servicios/{nombre}` — público

- Devuelve el servicio coincidente (`200`) o `404` (`ApiError`) si no existe.

### `POST /api/registro/servicios` — ADMIN o `X-Service-Key`

```json
{
  "nombre": "techretail-analitica",
  "url": "http://localhost:8095",
  "descripcion": "Analitica de ventas",
  "protocolo": "REST",
  "formato": "JSON",
  "version": "1.0"
}
```

- Respuesta `201` con el registro completo.
- `url` (y `wsdl` si se envía) debe ser `http` o `https` con host válido (`400` si no cumple).
- `nombre` único; duplicado → `409`.
- `PUT /api/registro/servicios/{nombre}` (`ADMIN` o `X-Service-Key`) permite actualizar metadatos o alternar `estado ∈ ACTIVO | INACTIVO` (`200`, o `404` si no existe).

## Matriz de seguridad

| Ruta | Público | CLIENTE | EMPLEADO | ADMIN |
| --- | --- | --- | --- | --- |
| `POST /api/auth/**` | sí | — | — | — |
| `GET /api/productos/**` | sí | sí | sí | sí |
| `POST/PUT /api/productos/**` | no | no | no | sí |
| `/api/clientes/**` | no | propio | sí | sí |
| `/api/pedidos/**` (`GET`/`POST`/`devolucion`) | no | propio | sí | sí |
| `PUT /api/pedidos/{id}/estado` | no | no | sí | sí |
| `/api/pagos/**` | no | propio | no | sí |
| `/api/inventario/**` | no | no | sí | sí |
| `/api/notificaciones/**` | no | propio | sí | sí |
| `/ws/facturacion`, `/ws/facturacion/**`, `/ws/facturacion.wsdl` | no | no | sí | sí |
| `POST /api/facturacion/boletas` | no | no | sí | sí |
| `/api/monitoreo/**`, `/api/auditoria/**` | no | no | sí | sí |
| `/api/usuarios/**` | no | no | no | sí |
| `GET /api/registro/servicios`, `GET /api/registro/servicios/{nombre}` | sí | sí | sí | sí |
| `POST/PUT /api/registro/servicios/**` | no | no | no | sí (o `X-Service-Key`) |
| `GET /v3/api-docs/**`, `GET /swagger-ui/**` (directo en REST) | sí | sí | sí | sí |
| `/internal/**` | no | no | no | no (solo `X-Service-Key`) |

En P3 se suman dos precisiones sobre esta matriz: `/ws/facturacion/**` también acepta `X-Service-Key` (identidad de servicio, pensada para Pedido en P5) y `/api/pagos/**` expone además `GET /api/pagos/pedido/{idPedido}` con la misma regla de propiedad que `GET /api/pagos/{id}`.

En P4 se implementa `/api/notificaciones/**`: exige JWT, `ADMIN`/`EMPLEADO` ven todo y un `CLIENTE` solo sus filas según el claim `idCliente`; sin ese claim responde `403`. Las notificaciones de `stock.bajo` no tienen cliente y solo las ven `ADMIN`/`EMPLEADO`.

En P6 el Gateway reescribe la cabecera `Location` de respuestas proxeadas para sustituir el host/puerto interno del microservicio por el origen público del Gateway, mantiene `Cross-Origin-Resource-Policy: same-origin` en todas sus respuestas y **no** expone `/v3/api-docs` ni `/swagger-ui` en `:8090` (solo quedan accesibles por `GET` directo en los 6 microservicios REST con `springdoc`).
