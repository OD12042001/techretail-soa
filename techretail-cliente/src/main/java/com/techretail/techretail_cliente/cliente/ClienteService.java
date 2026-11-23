package com.techretail.techretail_cliente.cliente;

import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio de clientes (S13).
 *
 * <p>Normaliza email (minusculas) y documento (sin espacios) antes de
 * comparar, de modo que {@code Ana@X.pe} y {@code ana@x.pe} no convivan como
 * dos clientes. Las unicidades reales las garantiza la V1; esta capa devuelve
 * un {@code 409} entendible antes de llegar a la base.</p>
 */
@Service
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return clientes.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(ClienteService::aResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return aResponse(buscar(id));
    }

    @Transactional
    public ClienteResponse crear(ClienteRequest peticion) {
        String email = normalizarEmail(peticion.email());
        String documento = peticion.numeroDocumento().trim();

        if (clientes.existsByEmailIgnoreCase(email)) {
            throw new ClienteDuplicadoException("email", email);
        }
        if (clientes.existsByNumeroDocumento(documento)) {
            throw new ClienteDuplicadoException("numeroDocumento", documento);
        }

        Cliente cliente = new Cliente();
        aplicar(cliente, peticion, email, documento);
        if (peticion.estado() == null || peticion.estado().isBlank()) {
            cliente.setEstado("ACTIVO");
        }

        return aResponse(clientes.save(cliente));
    }

    @Transactional
    public ClienteResponse actualizar(Long id, ClienteRequest peticion) {
        Cliente cliente = buscar(id);
        String email = normalizarEmail(peticion.email());
        String documento = peticion.numeroDocumento().trim();

        if (clientes.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ClienteDuplicadoException("email", email);
        }
        if (clientes.existsByNumeroDocumentoAndIdNot(documento, id)) {
            throw new ClienteDuplicadoException("numeroDocumento", documento);
        }

        aplicar(cliente, peticion, email, documento);
        return aResponse(clientes.save(cliente));
    }

    private Cliente buscar(Long id) {
        return clientes.findById(id).orElseThrow(() -> new ClienteNoEncontradoException(id));
    }

    private static void aplicar(Cliente cliente, ClienteRequest peticion, String email, String documento) {
        cliente.setNombres(peticion.nombres().trim());
        cliente.setTipoDocumento(peticion.tipoDocumento().trim().toUpperCase(Locale.ROOT));
        cliente.setNumeroDocumento(documento);
        cliente.setEmail(email);
        cliente.setTelefono(recortar(peticion.telefono()));
        cliente.setDireccion(recortar(peticion.direccion()));
        cliente.setCiudad(recortar(peticion.ciudad()));
        if (peticion.estado() != null && !peticion.estado().isBlank()) {
            cliente.setEstado(peticion.estado().trim().toUpperCase(Locale.ROOT));
        }
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String recortar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

    private static ClienteResponse aResponse(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombres(),
                cliente.getTipoDocumento(),
                cliente.getNumeroDocumento(),
                cliente.getEmail(),
                cliente.getTelefono(),
                cliente.getDireccion(),
                cliente.getCiudad(),
                cliente.getEstado(),
                cliente.getFechaRegistro());
    }
}
