package com.techretail.techretail_pago.pago;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de cobro simulado, idempotencia y propiedad (D5, D6).
 *
 * <p><b>Idempotencia.</b> La clave es la cabecera {@code Idempotency-Key} si
 * viene; si no, {@code PEDIDO-<idPedido>}. Repetir la clave con el mismo pedido
 * y el mismo monto devuelve el pago ya registrado sin volver a cobrar; repetirla
 * con otros datos es un {@code 409}. Ademas, un pedido nunca acumula dos pagos
 * aprobados: un segundo intento que aprobaria devuelve el aprobado existente.</p>
 *
 * <p><b>Datos de tarjeta.</b> Solo se persisten los ultimos cuatro digitos. El
 * PAN, el vencimiento, el CVV y el titular se usan en memoria y se descartan.</p>
 */
@Service
public class PagoService {

    /** Prefijo de la clave implicita cuando el cliente no envia la cabecera. */
    public static final String CLAVE_POR_PEDIDO = "PEDIDO-";

    private static final int LONGITUD_MAXIMA_CLAVE = 100;

    private final PagoRepository pagos;
    private final PagoAprobadoPublisher pagoAprobadoPublisher;

    public PagoService(PagoRepository pagos, PagoAprobadoPublisher pagoAprobadoPublisher) {
        this.pagos = pagos;
        this.pagoAprobadoPublisher = pagoAprobadoPublisher;
    }

    /**
     * @param idCliente claim {@code idCliente} del portador; {@code null} para ADMIN.
     * @param claveIdempotencia cabecera {@code Idempotency-Key}; puede ser null.
     */
    @Transactional
    public Registro registrar(PagoRequest peticion, Long idCliente, String claveIdempotencia) {
        String clave = normalizarClave(claveIdempotencia, peticion.idPedido());

        Optional<Pago> previo = pagos.findByClaveIdempotencia(clave);
        if (previo.isPresent()) {
            Pago existente = previo.get();
            verificarMismaIntencion(existente, peticion, clave);
            return new Registro(aResponse(existente), true);
        }

        // Un pedido no puede tener dos cobros aprobados: si ya existe uno, el
        // reintento devuelve ese pago en lugar de cobrar de nuevo.
        Optional<Pago> aprobado = pagos.findFirstByIdPedidoAndEstadoOrderByIdAsc(
                peticion.idPedido(), Pago.APROBADO);
        if (aprobado.isPresent()) {
            return new Registro(aResponse(aprobado.get()), true);
        }

        String ultimos4 = ultimos4(peticion.numeroTarjeta());

        Pago pago = new Pago();
        pago.setIdPedido(peticion.idPedido());
        pago.setIdCliente(idCliente);
        pago.setMonto(peticion.monto());
        pago.setMetodoPago(peticion.metodo().toUpperCase());
        pago.setUltimos4(ultimos4);
        pago.setEstado(TarjetaSimulador.estado(ultimos4));
        pago.setClaveIdempotencia(clave);

        Pago guardado = pagos.saveAndFlush(pago);
        guardado.setOperacion(referencia(guardado.getId()));
        guardado = pagos.save(guardado);

        if (Pago.APROBADO.equals(guardado.getEstado())) {
            pagoAprobadoPublisher.publicar(new PagoAprobadoPublisher.EventoPagoAprobado(
                    guardado.getId(),
                    guardado.getIdPedido(),
                    guardado.getMonto(),
                    guardado.getOperacion(),
                    guardado.getIdCliente()));
        }
        return new Registro(aResponse(guardado), false);
    }

    @Transactional(readOnly = true)
    public PagoResponse consultar(Long id, Long idCliente, boolean esAdmin) {
        Pago pago = buscar(id);
        verificarPropiedad(pago, idCliente, esAdmin);
        return aResponse(pago);
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> consultarPorPedido(Long idPedido, Long idCliente, boolean esAdmin) {
        List<Pago> intentos = pagos.findByIdPedidoOrderByIdAsc(idPedido);
        if (intentos.isEmpty()) {
            throw new PagoNoEncontradoException(idPedido);
        }
        for (Pago intento : intentos) {
            verificarPropiedad(intento, idCliente, esAdmin);
        }
        return intentos.stream().map(PagoService::aResponse).toList();
    }

    /** Lectura servicio-a-servicio: sin claim y sin validacion de propiedad. */
    @Transactional(readOnly = true)
    public PagoResponse consultarInterno(Long id) {
        return aResponse(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<PagoResponse> consultarPorPedidoInterno(Long idPedido) {
        return pagos.findByIdPedidoOrderByIdAsc(idPedido).stream()
                .map(PagoService::aResponse)
                .toList();
    }

    private Pago buscar(Long id) {
        return pagos.findById(id).orElseThrow(() -> new PagoNoEncontradoException(id));
    }

    private static void verificarPropiedad(Pago pago, Long idCliente, boolean esAdmin) {
        if (esAdmin) {
            return;
        }
        if (idCliente == null) {
            throw new AccesoDenegadoException("El token no identifica un cliente de negocio");
        }
        if (!idCliente.equals(pago.getIdCliente())) {
            throw new AccesoDenegadoException("El pago pertenece a otro cliente");
        }
    }

    private static void verificarMismaIntencion(Pago existente, PagoRequest peticion, String clave) {
        boolean mismoPedido = existente.getIdPedido().equals(peticion.idPedido());
        boolean mismoMonto = existente.getMonto().compareTo(peticion.monto()) == 0;
        if (!mismoPedido || !mismoMonto) {
            throw new IdempotenciaConflictoException(clave);
        }
    }

    private static String normalizarClave(String claveIdempotencia, Long idPedido) {
        String clave = claveIdempotencia == null || claveIdempotencia.isBlank()
                ? CLAVE_POR_PEDIDO + idPedido
                : claveIdempotencia.trim();
        if (clave.length() > LONGITUD_MAXIMA_CLAVE) {
            throw new SolicitudInvalidaException(
                    "La clave de idempotencia supera los " + LONGITUD_MAXIMA_CLAVE + " caracteres");
        }
        return clave;
    }

    private static String ultimos4(String numeroTarjeta) {
        return numeroTarjeta.substring(numeroTarjeta.length() - 4);
    }

    private static String referencia(Long id) {
        return "PAGO-" + id;
    }

    private static PagoResponse aResponse(Pago pago) {
        return new PagoResponse(
                pago.getId(),
                pago.getIdPedido(),
                pago.getEstado(),
                pago.getMonto(),
                pago.getOperacion(),
                pago.getUltimos4(),
                pago.getFecha());
    }

    /**
     * Resultado de un registro. {@code existente} es true cuando el pago ya
     * estaba registrado (reintento idempotente) y el controlador responde
     * {@code 200} en lugar de {@code 201}.
     */
    public record Registro(PagoResponse pago, boolean existente) {
    }
}
