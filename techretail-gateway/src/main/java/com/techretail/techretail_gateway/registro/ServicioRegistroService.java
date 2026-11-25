package com.techretail.techretail_gateway.registro;

import com.techretail.techretail_gateway.error.GatewayNegocioException;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de negocio y validacion del registro UDDI del Gateway (D10, P6).
 */
@Service
public class ServicioRegistroService {

    private static final Set<String> PROTOCOLOS = Set.of("REST", "SOAP");
    private static final Set<String> FORMATOS = Set.of("JSON", "XML");
    private static final Set<String> ESTADOS = Set.of("ACTIVO", "INACTIVO");

    private final ServicioRegistroRepository repository;

    public ServicioRegistroService(ServicioRegistroRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ServicioRegistrado> listar() {
        return repository.listarTodos();
    }

    @Transactional(readOnly = true)
    public ServicioRegistrado consultarPorNombre(String nombre) {
        String limpio = normalizarTexto(nombre, "nombre");
        if (limpio == null) {
            throw new GatewayNegocioException(HttpStatus.BAD_REQUEST, "nombre es obligatorio");
        }
        return repository.buscarPorNombre(limpio)
                .orElseThrow(() -> new GatewayNegocioException(
                        HttpStatus.NOT_FOUND,
                        "Servicio no encontrado en el registro: " + limpio));
    }

    @Transactional
    public ServicioRegistrado publicar(RegistroServicioRequest peticion) {
        DatosNormalizados datos = validarYNormalizar(peticion, peticion.nombre());
        if (repository.buscarPorNombre(datos.nombre()).isPresent()) {
            throw new GatewayNegocioException(
                    HttpStatus.CONFLICT,
                    "El servicio ya se encuentra registrado: " + datos.nombre());
        }

        return repository.insertar(
                datos.nombre(),
                datos.url(),
                datos.descripcion(),
                datos.protocolo(),
                datos.formato(),
                datos.wsdl(),
                datos.version(),
                datos.estado(),
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
    }

    @Transactional
    public ServicioRegistrado actualizar(String nombreRuta, RegistroServicioRequest peticion) {
        String objetivo = normalizarTexto(nombreRuta, "nombre");
        if (objetivo == null) {
            throw new GatewayNegocioException(HttpStatus.BAD_REQUEST, "nombre en la ruta es obligatorio");
        }
        ServicioRegistrado actual = repository.buscarPorNombre(objetivo)
                .orElseThrow(() -> new GatewayNegocioException(
                        HttpStatus.NOT_FOUND,
                        "Servicio no encontrado en el registro: " + objetivo));

        if (peticion.nombre() != null && !peticion.nombre().trim().equalsIgnoreCase(actual.nombre())) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del cuerpo no coincide con el servicio de la ruta");
        }

        DatosNormalizados datos = validarYNormalizar(peticion, actual.nombre());
        repository.actualizarPorNombre(
                actual.nombre(),
                datos.url(),
                datos.descripcion(),
                datos.protocolo(),
                datos.formato(),
                datos.wsdl(),
                datos.version(),
                datos.estado());

        return repository.buscarPorNombre(actual.nombre()).orElseThrow();
    }

    private static DatosNormalizados validarYNormalizar(RegistroServicioRequest peticion, String nombreBase) {
        String nombre = normalizarTexto(nombreBase, "nombre");
        if (nombre == null || !nombre.matches("[a-zA-Z0-9._-]+")) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    "nombre solo admite letras, digitos, guiones, puntos o guion bajo");
        }

        String url = validarUrlHttp(peticion.url(), "url");
        String descripcion = normalizarTexto(peticion.descripcion(), "descripcion");

        String protocolo = normalizarCatalogo(peticion.protocolo(), "protocolo", "REST", PROTOCOLOS);
        String formato = normalizarCatalogo(
                peticion.formato(),
                "formato",
                "SOAP".equals(protocolo) ? "XML" : "JSON",
                FORMATOS);
        String estado = normalizarCatalogo(peticion.estado(), "estado", "ACTIVO", ESTADOS);

        String wsdl = normalizarTexto(peticion.wsdl(), "wsdl");
        if (wsdl != null) {
            wsdl = validarUrlHttp(wsdl, "wsdl");
        }

        String version = normalizarTexto(peticion.version(), "version");
        if (version == null) {
            version = "1.0";
        }

        return new DatosNormalizados(nombre, url, descripcion, protocolo, formato, wsdl, version, estado);
    }

    private static String validarUrlHttp(String cruda, String campo) {
        String limpia = normalizarTexto(cruda, campo);
        if (limpia == null) {
            throw new GatewayNegocioException(HttpStatus.BAD_REQUEST, campo + " es obligatoria");
        }
        final URI uri;
        try {
            uri = URI.create(limpia);
        } catch (IllegalArgumentException ex) {
            throw new GatewayNegocioException(HttpStatus.BAD_REQUEST, campo + " no tiene un formato URI valido");
        }
        String esquema = uri.getScheme();
        String host = uri.getHost();
        if (esquema == null
                || (!"http".equalsIgnoreCase(esquema) && !"https".equalsIgnoreCase(esquema))
                || host == null
                || host.isBlank()) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    campo + " debe ser una URL http o https con host valido");
        }
        return limpia;
    }

    private static String normalizarCatalogo(
            String valor,
            String campo,
            String porDefecto,
            Set<String> permitidos) {
        String limpio = normalizarTexto(valor, campo);
        String efectivo = limpio == null ? porDefecto : limpio.toUpperCase();
        if (!permitidos.contains(efectivo)) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    campo + " fuera del catalogo permitido: " + permitidos);
        }
        return efectivo;
    }

    private static String normalizarTexto(String valor, String campo) {
        if (valor == null) {
            return null;
        }
        if (valor.indexOf('\0') >= 0) {
            throw new GatewayNegocioException(
                    HttpStatus.BAD_REQUEST,
                    campo + " contiene caracteres nulos no permitidos");
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private record DatosNormalizados(
            String nombre,
            String url,
            String descripcion,
            String protocolo,
            String formato,
            String wsdl,
            String version,
            String estado) {
    }
}
