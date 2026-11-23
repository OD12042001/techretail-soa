# Contratos congelados — Fase P1 (v2, con P2 aplicada)

Este documento fija los contratos que las fases P2–P7 deben respetar. Cualquier cambio de forma, nombre de campo, código de estado o semántica requiere una decisión explícita y una nueva versión de este archivo.

> **v2 (P2):** Cliente e Inventario se alinean con las migraciones V1 y el Avance2 (`nombres`, `tipoDocumento`, `numeroDocumento`, `ciudad`, `idTienda`). Se documentan `idCliente` en el JWT, la gestión de usuarios/roles y el contrato real de reservas.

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

### `POST /api/pedidos` — autenticado

```json
{
  "items": [
    { "idProducto": 10, "cantidad": 2 },
    { "idProducto": 15, "cantidad": 1 }
  ],
  "metodoPago": "TARJETA"
}
```

- Para CLIENTE, `idCliente` se obtiene del JWT. Para ADMIN/EMPLEADO se puede enviar `idCliente` explícito.
- El servidor consulta Producto y calcula los importes. El cliente no envía precios, subtotales ni totales.
- Los precios de Producto incluyen IGV. Cálculo:
  - `total = Σ(precioUnitario × cantidad)`
  - `baseImponible = total / 1.18` (2 decimales, HALF_UP)
  - `igv = total − baseImponible`
- Respuesta `201`:

```json
{
  "id": 1001,
  "idCliente": 42,
  "estado": "PENDIENTE",
  "items": [
    {
      "idProducto": 10,
      "nombre": "Laptop Pro",
      "cantidad": 2,
      "precioUnitario": 3500.00,
      "subtotal": 7000.00
    }
  ],
  "baseImponible": 5932.20,
  "igv": 1067.80,
  "total": 7000.00,
  "fechaCreacion": "2026-11-21T15:30:00"
}
```

- Estados: `PENDIENTE`, `CONFIRMADO`, `PAGADO`, `FACTURADO`, `CANCELADO`, `ERROR`.
- `GET /api/pedidos/{id}`: dueño o ADMIN/EMPLEADO.
- `GET /api/pedidos`: CLIENTE ve solo los suyos; ADMIN/EMPLEADO ven todos.
- `POST /api/pedidos/{id}/cancelar`: dueño o ADMIN; solo desde `PENDIENTE` o `CONFIRMADO`; si no, `409`.
- `Idempotency-Key` es opcional; si se repite, devuelve el mismo pedido.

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
- Un pago `RECHAZADO` deja el pedido en `PENDIENTE` y publica `pago.rechazado`.

**Precisión P3 (implementado).**

- **Idempotencia.** La clave es la cabecera opcional `Idempotency-Key`; si no viene, se usa `PEDIDO-<idPedido>`. Repetir la clave con el mismo `idPedido` y el mismo `monto` devuelve el pago ya registrado con **`200`** y el mismo cuerpo (no vuelve a cobrar). La misma clave con otro pedido u otro monto → **`409`**. Además, un pedido nunca acumula dos pagos `APROBADO`: un segundo intento que aprobaría devuelve el aprobado existente con `200`. Un pago `RECHAZADO` sí admite un nuevo intento enviando otra clave.
- **Consulta por pedido.** `GET /api/pagos/pedido/{idPedido}` devuelve la **lista** de intentos del pedido, del más antiguo al más nuevo (`200`), o `404` si no hay ninguno. Misma regla de propiedad que `GET /api/pagos/{id}`: dueño o `ADMIN`; otro cliente → `403`.
- **Ruta interna.** `GET /internal/pagos/{id}` y `GET /internal/pagos/pedido/{idPedido}` exigen `X-Service-Key` y no aplican el claim `idCliente`. El gateway no enruta `/internal/**`.
- **Roles.** `POST /api/pagos` exige `ADMIN` o `CLIENTE`; un `CLIENTE` sin claim `idCliente` recibe `403` (no puede tener pagos propios). `EMPLEADO` → `403`.
- **Evento.** `pago.aprobado` se publica detrás de `PagoAprobadoPublisher`; en P3 la implementación por defecto es no-op hasta conectar RabbitMQ en P4.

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
- Cuando `stockDisponible <= stockMinimo` se persiste una alerta `PENDIENTE` y se publica `stock.bajo` mediante `StockBajoPublisher`. En P2 la implementación por defecto es un no-op; en P4 se conecta a RabbitMQ.

## Eventos RabbitMQ

- Exchange: `techretail.eventos` (topic, durable).
- Envelope:

```json
{
  "eventoId": "evt-20261121-0001",
  "tipo": "pedido.creado",
  "ocurridoEn": "2026-11-21T15:30:00-05:00",
  "idPedido": 1001,
  "idCliente": 42,
  "datos": {
    "total": 7000.00,
    "estado": "PENDIENTE"
  }
}
```

- Routing keys:
  - `pedido.creado`, `pedido.confirmado`, `pedido.cancelado`
  - `pago.aprobado`, `pago.rechazado`
  - `inventario.reservado`, `inventario.confirmado`, `inventario.liberado`
  - `factura.emitida`
- Colas durables:
  - `techretail.notificacion`: bindings `pedido.*`, `pago.*`, `inventario.*`, `factura.*`.
  - `techretail.pedido`: bindings `pago.*`, `inventario.*`, `factura.*`.
- Reintentos acotados; después de agotarlos, mensaje a `techretail.eventos.dlq`.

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

## Registro de servicios (UDDI-like)

### `GET /api/registro/servicios` — público

```json
[
  {
    "id": 1,
    "nombre": "techretail-producto",
    "url": "http://techretail-producto:8082",
    "descripcion": "Catalogo de productos",
    "version": "1.0",
    "estado": "ACTIVO"
  }
]
```

### `POST /api/registro/servicios` — ADMIN

```json
{
  "nombre": "techretail-pedido",
  "url": "http://techretail-pedido:8083",
  "descripcion": "Orquestador de pedidos",
  "version": "1.0"
}
```

- `nombre` único; duplicado → `409`.
- `estado` ∈ `ACTIVO | INACTIVO`.

## Matriz de seguridad

| Ruta | Público | CLIENTE | EMPLEADO | ADMIN |
| --- | --- | --- | --- | --- |
| `POST /api/auth/**` | sí | — | — | — |
| `GET /api/productos/**` | sí | sí | sí | sí |
| `POST/PUT /api/productos/**` | no | no | no | sí |
| `/api/clientes/**` | no | propio | sí | sí |
| `/api/pedidos/**` | no | propio | sí | sí |
| `/api/pagos/**` | no | propio | no | sí |
| `/api/inventario/**` | no | no | sí | sí |
| `/api/notificaciones/**` | no | propio | sí | sí |
| `/ws/facturacion/**` | no | no | sí | sí |
| `/api/monitoreo/**`, `/api/auditoria/**` | no | no | sí | sí |
| `/api/usuarios/**` | no | no | no | sí |
| `/api/registro/servicios` GET | sí | sí | sí | sí |
| `/api/registro/servicios` POST | no | no | no | sí |
| `/internal/**` | no | no | no | no (solo `X-Service-Key`) |

En P3 se suman dos precisiones sobre esta matriz: `/ws/facturacion/**` también acepta `X-Service-Key` (identidad de servicio, pensada para Pedido en P5) y `/api/pagos/**` expone además `GET /api/pagos/pedido/{idPedido}` con la misma regla de propiedad que `GET /api/pagos/{id}`.
