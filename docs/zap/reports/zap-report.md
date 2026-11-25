# ZAP Scanning Report

ZAP by [Checkmarx](https://checkmarx.com/).


## Summary of Alerts

| Risk Level | Number of Alerts |
| --- | --- |
| High | 0 |
| Medium | 0 |
| Low | 0 |
| Informational | 3 |




## Insights

| Level | Reason | Site | Description | Statistic |
| --- | --- | --- | --- | --- |
| Medium | Exceeded High | http://host.docker.internal:8090 | Percentage of responses with status code 4xx | 87 % |
| Low | Warning |  | ZAP errors logged - see the zap.log file for details | 35    |
| Low | Warning |  | ZAP warnings logged - see the zap.log file for details | 35    |
| Low | Exceeded High | http://host.docker.internal:8090 | Percentage of slow responses | 52 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of responses with status code 2xx | 12 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with content type application/json | 61 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with content type text/xml | 1 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with method GET | 42 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with method POST | 51 % |
| Info | Informational | http://host.docker.internal:8090 | Percentage of endpoints with method PUT | 5 % |
| Info | Informational | http://host.docker.internal:8090 | Count of total endpoints | 219    |







## Alerts

| Name | Risk Level | Number of Instances |
| --- | --- | --- |
| A Client Error response code was returned by the server | Informational | 208 |
| Non-Storable Content | Informational | Systemic |
| WSDL File Detection | Informational | 1 |




## Alert Detail



### [ A Client Error response code was returned by the server ](https://www.zaproxy.org/docs/alerts/100000/)



##### Informational (High)

### Description

A response code of 400 was returned by the server.
This may indicate that the application is failing to handle unexpected input correctly.
Raised by the 'Alert on HTTP Response Code Error' script

* URL: http://host.docker.internal:8090
  * Node Name: `http://host.docker.internal:8090`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/
  * Node Name: `http://host.docker.internal:8090/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/240785916937177010
  * Node Name: `http://host.docker.internal:8090/240785916937177010`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/actuator/
  * Node Name: `http://host.docker.internal:8090/actuator/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/actuator/2874672186458128961
  * Node Name: `http://host.docker.internal:8090/actuator/2874672186458128961`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api
  * Node Name: `http://host.docker.internal:8090/api`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/
  * Node Name: `http://host.docker.internal:8090/api/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/3201564229323023743
  * Node Name: `http://host.docker.internal:8090/api/3201564229323023743`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auditoria%3F=
  * Node Name: `http://host.docker.internal:8090/api/auditoria`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auditoria%3Flimite=http%253A%252F%252Fwww.google.com%252F
  * Node Name: `http://host.docker.internal:8090/api/auditoria (limite)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auditoria/
  * Node Name: `http://host.docker.internal:8090/api/auditoria/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auditoria/5057442586137233395
  * Node Name: `http://host.docker.internal:8090/api/auditoria/5057442586137233395`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auditoria/resumen/
  * Node Name: `http://host.docker.internal:8090/api/auditoria/resumen/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth
  * Node Name: `http://host.docker.internal:8090/api/auth`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/
  * Node Name: `http://host.docker.internal:8090/api/auth/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/8014286415330142237
  * Node Name: `http://host.docker.internal:8090/api/auth/8014286415330142237`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/actuator/health
  * Node Name: `http://host.docker.internal:8090/api/auth/actuator/health`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/
  * Node Name: `http://host.docker.internal:8090/api/clientes/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/1/
  * Node Name: `http://host.docker.internal:8090/api/clientes/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/7495919275377249441
  * Node Name: `http://host.docker.internal:8090/api/clientes/7495919275377249441`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/facturacion
  * Node Name: `http://host.docker.internal:8090/api/facturacion`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/facturacion/
  * Node Name: `http://host.docker.internal:8090/api/facturacion/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/facturacion/5335251749745584308
  * Node Name: `http://host.docker.internal:8090/api/facturacion/5335251749745584308`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario
  * Node Name: `http://host.docker.internal:8090/api/inventario`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `405`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/
  * Node Name: `http://host.docker.internal:8090/api/inventario/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1
  * Node Name: `http://host.docker.internal:8090/api/inventario/1`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1/
  * Node Name: `http://host.docker.internal:8090/api/inventario/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1/1/
  * Node Name: `http://host.docker.internal:8090/api/inventario/1/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1/1703511201183548278
  * Node Name: `http://host.docker.internal:8090/api/inventario/1/1703511201183548278`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/8501044957798992031
  * Node Name: `http://host.docker.internal:8090/api/inventario/8501044957798992031`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/alertas/
  * Node Name: `http://host.docker.internal:8090/api/inventario/alertas/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo
  * Node Name: `http://host.docker.internal:8090/api/monitoreo`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/3905728991733383731
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/3905728991733383731`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/estado/
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/estado/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/historial%3F=
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/historial`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/historial%3Flimite=http%253A%252F%252Fwww.google.com%252F
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/historial (limite)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/monitoreo/historial/
  * Node Name: `http://host.docker.internal:8090/api/monitoreo/historial/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/notificaciones/
  * Node Name: `http://host.docker.internal:8090/api/notificaciones/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/notificaciones/1/
  * Node Name: `http://host.docker.internal:8090/api/notificaciones/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/notificaciones/5584104067721909709
  * Node Name: `http://host.docker.internal:8090/api/notificaciones/5584104067721909709`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos
  * Node Name: `http://host.docker.internal:8090/api/pagos`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `405`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/
  * Node Name: `http://host.docker.internal:8090/api/pagos/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/1/
  * Node Name: `http://host.docker.internal:8090/api/pagos/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/762554261135225573
  * Node Name: `http://host.docker.internal:8090/api/pagos/762554261135225573`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/pedido
  * Node Name: `http://host.docker.internal:8090/api/pagos/pedido`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/pedido/
  * Node Name: `http://host.docker.internal:8090/api/pagos/pedido/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/pedido/1/
  * Node Name: `http://host.docker.internal:8090/api/pagos/pedido/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/pedido/6595941031436256443
  * Node Name: `http://host.docker.internal:8090/api/pagos/pedido/6595941031436256443`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/
  * Node Name: `http://host.docker.internal:8090/api/pedidos/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/1147988997438208759
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/1147988997438208759`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/4777437063561971940
  * Node Name: `http://host.docker.internal:8090/api/pedidos/4777437063561971940`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos%3Fcategoria=3&q=monitor&=
  * Node Name: `http://host.docker.internal:8090/api/productos (categoria,q)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos%3Fcategoria=http%253A%252F%252Fwww.google.com%252F&q=monitor&soloDisponibles=false
  * Node Name: `http://host.docker.internal:8090/api/productos (categoria,q,soloDisponibles)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos%3Fcategoria=3&=&soloDisponibles=false
  * Node Name: `http://host.docker.internal:8090/api/productos (categoria,soloDisponibles)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos%3F=&q=monitor&soloDisponibles=false
  * Node Name: `http://host.docker.internal:8090/api/productos (q,soloDisponibles)`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/
  * Node Name: `http://host.docker.internal:8090/api/productos/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/1/
  * Node Name: `http://host.docker.internal:8090/api/productos/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/1687348983133472908
  * Node Name: `http://host.docker.internal:8090/api/productos/1687348983133472908`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/categorias/
  * Node Name: `http://host.docker.internal:8090/api/productos/categorias/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro
  * Node Name: `http://host.docker.internal:8090/api/registro`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/
  * Node Name: `http://host.docker.internal:8090/api/registro/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/5338870401787984698
  * Node Name: `http://host.docker.internal:8090/api/registro/5338870401787984698`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/4569694110901831222
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/4569694110901831222`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/techretail-producto/
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/techretail-producto/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/
  * Node Name: `http://host.docker.internal:8090/api/usuarios/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1/
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1/177254173337246366
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1/177254173337246366`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/8384182617381477272
  * Node Name: `http://host.docker.internal:8090/api/usuarios/8384182617381477272`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws
  * Node Name: `http://host.docker.internal:8090/ws`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/
  * Node Name: `http://host.docker.internal:8090/ws/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/2528456728058259917
  * Node Name: `http://host.docker.internal:8090/ws/2528456728058259917`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion.wsdl/
  * Node Name: `http://host.docker.internal:8090/ws/facturacion.wsdl/`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/login
  * Node Name: `http://host.docker.internal:8090/api/auth/login ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `401`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/login/
  * Node Name: `http://host.docker.internal:8090/api/auth/login/ ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/registro
  * Node Name: `http://host.docker.internal:8090/api/auth/registro ()({usuario,password,nombre})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/registro
  * Node Name: `http://host.docker.internal:8090/api/auth/registro ()({usuario,password,nombre})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/registro/
  * Node Name: `http://host.docker.internal:8090/api/auth/registro/ ()({usuario,password,nombre})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes
  * Node Name: `http://host.docker.internal:8090/api/clientes ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes
  * Node Name: `http://host.docker.internal:8090/api/clientes ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/
  * Node Name: `http://host.docker.internal:8090/api/clientes/ ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/facturacion/boletas
  * Node Name: `http://host.docker.internal:8090/api/facturacion/boletas ()({ruc,monto,descripcion,idPedido})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/facturacion/boletas/
  * Node Name: `http://host.docker.internal:8090/api/facturacion/boletas/ ()({ruc,monto,descripcion,idPedido})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario
  * Node Name: `http://host.docker.internal:8090/api/inventario ()({idProducto,idTienda,stock,stockMinimo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario
  * Node Name: `http://host.docker.internal:8090/api/inventario ()({idProducto,idTienda,stock,stockMinimo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/
  * Node Name: `http://host.docker.internal:8090/api/inventario/ ()({idProducto,idTienda,stock,stockMinimo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos
  * Node Name: `http://host.docker.internal:8090/api/pagos ()({idPedido,monto,metodo,numeroTarjeta,titular,vencimiento,cvv})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pagos/
  * Node Name: `http://host.docker.internal:8090/api/pagos/ ()({idPedido,monto,metodo,numeroTarjeta,titular,vencimiento,cvv})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos
  * Node Name: `http://host.docker.internal:8090/api/pedidos ()({idCliente,items:[{idProducto,idTienda,cantidad}],metodoPago,ruc,numeroTarjeta,marca,cuotas,titular,vencimiento,cvv,pago:{numeroTarjeta,marca,cuotas,titular,vencimiento,cvv}})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos
  * Node Name: `http://host.docker.internal:8090/api/pedidos ()({idCliente,items:[{idProducto,idTienda,cantidad}],metodoPago,ruc,numeroTarjeta,marca,cuotas,titular,vencimiento,cvv,pago:{numeroTarjeta,marca,cuotas,titular,vencimiento,cvv}})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/
  * Node Name: `http://host.docker.internal:8090/api/pedidos/ ()({idCliente,items:[{idProducto,idTienda,cantidad}],metodoPago,ruc,numeroTarjeta,marca,cuotas,titular,vencimiento,cvv,pago:{numeroTarjeta,marca,cuotas,titular,vencimiento,cvv}})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/devolucion
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/devolucion ()({motivo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/devolucion
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/devolucion ()({motivo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/devolucion/
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/devolucion/ ()({motivo})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos
  * Node Name: `http://host.docker.internal:8090/api/productos ()({nombre,descripcion,precio,idCategoria,stockReferencial,disponible})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/
  * Node Name: `http://host.docker.internal:8090/api/productos/ ()({nombre,descripcion,precio,idCategoria,stockReferencial,disponible})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/categorias
  * Node Name: `http://host.docker.internal:8090/api/productos/categorias ()({nombre,descripcion})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/categorias/
  * Node Name: `http://host.docker.internal:8090/api/productos/categorias/ ()({nombre,descripcion})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios ()({nombre,url,descripcion,protocolo,formato,wsdl,version,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios ()({nombre,url,descripcion,protocolo,formato,wsdl,version,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/ ()({nombre,url,descripcion,protocolo,formato,wsdl,version,estado})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/computeMetadata/v1/
  * Node Name: `http://host.docker.internal:8090/computeMetadata/v1/ ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/latest/meta-data/
  * Node Name: `http://host.docker.internal:8090/latest/meta-data/ ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/metadata/instance
  * Node Name: `http://host.docker.internal:8090/metadata/instance ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/metadata/v1
  * Node Name: `http://host.docker.internal:8090/metadata/v1 ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/opc/v1/instance/
  * Node Name: `http://host.docker.internal:8090/opc/v1/instance/ ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/opc/v2/instance/
  * Node Name: `http://host.docker.internal:8090/opc/v2/instance/ ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/openstack/latest/meta_data.json
  * Node Name: `http://host.docker.internal:8090/openstack/latest/meta_data.json ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()( response.write({0}*{1}) )`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(" response.write(208,630*898,979) ")`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("')`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(")`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(","<soapenv:Envelope xmlns:soapenv,cat /etc/passwd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(","<soapenv:Envelope xmlns:soapenv,type %SYSTEMROOT%\win.ini)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("/><xsl:value-of select)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(";print(chr(122).chr(97).chr(112).chr(95...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("<soapenv:Envelope xmlns:soapenv)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("<soapenv:Envelope xmlns:soapenv,',cat /etc/passwd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("<soapenv:Envelope xmlns:soapenv,',type %SYSTEMROOT%\win.ini)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("<soapenv:Envelope xmlns:soapenv,cat /etc/passwd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("<soapenv:Envelope xmlns:soapenv,type %SYSTEMROOT%\win.ini)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()("><!--#EXEC cmd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(#set($engine)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(#{%x(sleep 15)})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(#{global.process.mainModule.require('chi...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(${@print(chr(122).chr(97).chr(112).chr(9...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(${__import__("subprocess").check_output(...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()('()`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(')`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(';print(chr(122).chr(97).chr(112).chr(95...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(2672223470687598513.owasp.org)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(5;URL)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(;)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(;print(chr(122).chr(97).chr(112).chr(95)...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<!--#EXEC cmd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<!--)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<#assign ex)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<%)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<xsl:value-of select)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<xsl:value-of>)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(<xsl:variable name)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(Set-cookie: Tamper)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(URL)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(ZAP %1!s%2!s%3!s%4!s%5!s%6!s%7!s%8!s%9!s...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(ZAP%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%n%s%...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(ZAP)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(]]>)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(aHqwbCPDIobOqqhggdcORQktAyvIKKdcELTJkUZJ...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(any
Set-cookie: Tamper)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(any
Set-cookie: Tamper)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(any?
Set-cookie: Tamper)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(any?
Set-cookie: Tamper)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(cat /etc/passwd)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(get-help)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://\2672223470687598513.owasp.org)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://www.google.com)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://www.google.com/)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://www.google.com/search?q)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://www.google.com:80/)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(http://www.google.com:80/search?q)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(https://2672223470687598513.owasp.org)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(https://2672223470687598513.owasp.org/?"...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(https://\2672223470687598513.owasp.org)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(response.write(208,630*898,979))`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(system-property('xsl:vendor')/>)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(type %SYSTEMROOT%\win.ini)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(www.google.com)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(www.google.com/)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(www.google.com/search?q)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(www.google.com:80/)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(www.google.com:80/search?q)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj 7700*7327 zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj#set($x)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj#{4008*1122}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj${2544*6704}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj<%)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj<p th:text)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{#1451*3965}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{7183*4132}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{@4492*2165}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{@math key)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{{)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{{34830|add:43980}}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{{9068*1709}}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()(zj{{print "9384" "2212"}}zj)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()({system("sleep 15")})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()({{"".__class__.__mro__[1].__subclasses__...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()({{)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()({{__import__("subprocess").check_output(...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion
  * Node Name: `http://host.docker.internal:8090/ws/facturacion ()({{range.constructor("return eval(\"globa...)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/ws/facturacion/
  * Node Name: `http://host.docker.internal:8090/ws/facturacion/ ()("<soapenv:Envelope xmlns:soapenv)`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/1
  * Node Name: `http://host.docker.internal:8090/api/clientes/1 ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/1
  * Node Name: `http://host.docker.internal:8090/api/clientes/1 ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `409`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/1/
  * Node Name: `http://host.docker.internal:8090/api/clientes/1/ ()({nombres,tipoDocumento,numeroDocumento,email,telefono,direccion,ciudad,estado})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1/1
  * Node Name: `http://host.docker.internal:8090/api/inventario/1/1 ()({stock,stockMinimo})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/inventario/1/1/
  * Node Name: `http://host.docker.internal:8090/api/inventario/1/1/ ()({stock,stockMinimo})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/estado
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/estado ()({estado,motivo,numeroFactura})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/pedidos/1/estado/
  * Node Name: `http://host.docker.internal:8090/api/pedidos/1/estado/ ()({estado,motivo,numeroFactura})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/1
  * Node Name: `http://host.docker.internal:8090/api/productos/1 ()({nombre,descripcion,precio,idCategoria,stockReferencial,disponible})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/productos/1/
  * Node Name: `http://host.docker.internal:8090/api/productos/1/ ()({nombre,descripcion,precio,idCategoria,stockReferencial,disponible})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/techretail-producto
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/techretail-producto ()({nombre,url,descripcion,protocolo,formato,wsdl,version,estado})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/registro/servicios/techretail-producto/
  * Node Name: `http://host.docker.internal:8090/api/registro/servicios/techretail-producto/ ()({nombre,url,descripcion,protocolo,formato,wsdl,version,estado})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1/rol
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1/rol ()({rol})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `400`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1/rol/
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1/rol/ ()({rol})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `404`
  * Other Info: ``


Instances: 208

### Solution



### Reference



#### CWE Id: [ 388 ](https://cwe.mitre.org/data/definitions/388.html)


#### WASC Id: 20

#### Source ID: 4

### [ Non-Storable Content ](https://www.zaproxy.org/docs/alerts/10049/)



##### Informational (Medium)

### Description

The response contents are not storable by caching components such as proxy servers. If the response does not contain sensitive, personal or user-specific information, it may benefit from being stored and cached, to improve performance.

* URL: http://host.docker.internal:8090/api/clientes
  * Node Name: `http://host.docker.internal:8090/api/clientes`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/clientes/1
  * Node Name: `http://host.docker.internal:8090/api/clientes/1`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/login
  * Node Name: `http://host.docker.internal:8090/api/auth/login ()({usuario,password})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/auth/registro
  * Node Name: `http://host.docker.internal:8090/api/auth/registro ()({usuario,password,nombre})`
  * Method: `POST`
  * Parameter: ``
  * Attack: ``
  * Evidence: `no-store`
  * Other Info: ``
* URL: http://host.docker.internal:8090/api/usuarios/1/rol
  * Node Name: `http://host.docker.internal:8090/api/usuarios/1/rol ()({rol})`
  * Method: `PUT`
  * Parameter: ``
  * Attack: ``
  * Evidence: `PUT `
  * Other Info: ``

Instances: Systemic


### Solution

The content may be marked as storable by ensuring that the following conditions are satisfied:
The request method must be understood by the cache and defined as being cacheable ("GET", "HEAD", and "POST" are currently defined as cacheable)
The response status code must be understood by the cache (one of the 1XX, 2XX, 3XX, 4XX, or 5XX response classes are generally understood)
The "no-store" cache directive must not appear in the request or response header fields
For caching by "shared" caches such as "proxy" caches, the "private" response directive must not appear in the response
For caching by "shared" caches such as "proxy" caches, the "Authorization" header field must not appear in the request, unless the response explicitly allows it (using one of the "must-revalidate", "public", or "s-maxage" Cache-Control response directives)
In addition to the conditions above, at least one of the following conditions must also be satisfied by the response:
It must contain an "Expires" header field
It must contain a "max-age" response directive
For "shared" caches such as "proxy" caches, it must contain a "s-maxage" response directive
It must contain a "Cache Control Extension" that allows it to be cached
It must have a status code that is defined as cacheable by default (200, 203, 204, 206, 300, 301, 404, 405, 410, 414, 501).

### Reference


* [ https://datatracker.ietf.org/doc/html/rfc7234 ](https://datatracker.ietf.org/doc/html/rfc7234)
* [ https://datatracker.ietf.org/doc/html/rfc7231 ](https://datatracker.ietf.org/doc/html/rfc7231)
* [ https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html ](https://www.w3.org/Protocols/rfc2616/rfc2616-sec13.html)


#### CWE Id: [ 524 ](https://cwe.mitre.org/data/definitions/524.html)


#### WASC Id: 13

#### Source ID: 3

### [ WSDL File Detection ](https://www.zaproxy.org/docs/alerts/90030/)



##### Informational (Medium)

### Description

A WSDL File has been detected.

* URL: http://host.docker.internal:8090/ws/facturacion.wsdl
  * Node Name: `http://host.docker.internal:8090/ws/facturacion.wsdl`
  * Method: `GET`
  * Parameter: ``
  * Attack: ``
  * Evidence: `text/xml`
  * Other Info: `A WSDL File has been detected.`


Instances: 1

### Solution

Make your WSDL files visible only for technical issues (ex: testing purposes).

### Reference



#### CWE Id: [ 651 ](https://cwe.mitre.org/data/definitions/651.html)


#### WASC Id: 13

#### Source ID: 3


