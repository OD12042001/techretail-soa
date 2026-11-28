package com.techretail.techretail_facturacion_sunat.facturacion;

import com.techretail.facturacion.FacturaRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Emision de comprobantes contra el mock de SUNAT (D9).
 *
 * <p>El mock es determinista: RUC terminado en {@code 0} → {@code EMITIDA},
 * terminado en {@code 1} → {@code RECHAZADA}, cualquier otro → {@code EMITIDA}.
 * La factura se persiste en ambos casos para conservar el intento, y el numero
 * correlativo {@code F001-########} se deriva del id generado.</p>
 */
@Service
public class FacturaService {

    private static final String SERIE = "F001-";

    private final FacturaRepository facturas;

    public FacturaService(FacturaRepository facturas) {
        this.facturas = facturas;
    }

    @Transactional
    public Factura emitir(FacturaRequest peticion) {
        validar(peticion);

        Factura factura = new Factura();
        factura.setRuc(peticion.getRuc().trim());
        factura.setMonto(peticion.getMonto());
        factura.setDescripcion(peticion.getDescripcion().trim());
        factura.setIdPedido(peticion.getIdPedido());
        factura.setEstado(mockSunat(peticion.getRuc().trim()));
        factura.setFechaEmision(LocalDate.now());

        Factura guardada = facturas.saveAndFlush(factura);
        guardada.setNumeroFactura(numero(guardada.getId()));
        return facturas.save(guardada);
    }

    @Transactional(readOnly = true)
    public Optional<Factura> buscarPorPedido(Long idPedido) {
        return facturas.findFirstByIdPedidoOrderByIdAsc(idPedido);
    }

    private static void validar(FacturaRequest peticion) {
        if (peticion == null) {
            throw new FacturaRequestInvalidaException("La peticion FacturaRequest es obligatoria");
        }
        String ruc = peticion.getRuc() == null ? "" : peticion.getRuc().trim();
        if (!ruc.matches("\\d{11}")) {
            throw new FacturaRequestInvalidaException("ruc debe tener exactamente 11 digitos");
        }
        BigDecimal monto = peticion.getMonto();
        if (monto == null || monto.signum() <= 0) {
            throw new FacturaRequestInvalidaException("monto debe ser un decimal positivo");
        }
        if (peticion.getDescripcion() == null || peticion.getDescripcion().isBlank()) {
            throw new FacturaRequestInvalidaException("descripcion no puede estar vacia");
        }
    }

    static String mockSunat(String ruc) {
        return ruc.endsWith("1") ? Factura.RECHAZADA : Factura.EMITIDA;
    }

    static String numero(Long id) {
        return SERIE + "%08d".formatted(id);
    }
}
