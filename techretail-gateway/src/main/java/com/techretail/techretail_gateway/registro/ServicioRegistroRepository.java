package com.techretail.techretail_gateway.registro;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * Acceso JDBC sobre {@code servicios_registro} en {@code db_esb} (D10, P6).
 */
@Repository
public class ServicioRegistroRepository {

    private static final String COLUMNAS = """
            id, nombre, url, descripcion, protocolo, formato, wsdl, version, estado, fecha_registro
            """;

    private static final RowMapper<ServicioRegistrado> MAPPER = ServicioRegistroRepository::mapear;

    private final JdbcTemplate jdbcTemplate;

    public ServicioRegistroRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ServicioRegistrado> listarTodos() {
        return jdbcTemplate.query(
                "SELECT " + COLUMNAS + " FROM servicios_registro ORDER BY id ASC",
                MAPPER);
    }

    public Optional<ServicioRegistrado> buscarPorNombre(String nombre) {
        List<ServicioRegistrado> filas = jdbcTemplate.query(
                "SELECT " + COLUMNAS + " FROM servicios_registro WHERE LOWER(nombre) = LOWER(?)",
                MAPPER,
                nombre);
        return filas.isEmpty() ? Optional.empty() : Optional.of(filas.getFirst());
    }

    public ServicioRegistrado insertar(
            String nombre,
            String url,
            String descripcion,
            String protocolo,
            String formato,
            String wsdl,
            String version,
            String estado,
            LocalDateTime fechaRegistro) {

        jdbcTemplate.update(
                """
                INSERT INTO servicios_registro
                    (nombre, url, descripcion, protocolo, formato, wsdl, version, estado, fecha_registro)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                nombre,
                url,
                descripcion,
                protocolo,
                formato,
                wsdl,
                version,
                estado,
                Timestamp.valueOf(fechaRegistro));

        return buscarPorNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("No se pudo recuperar el servicio recien insertado: " + nombre));
    }

    public int actualizarPorNombre(
            String nombreExistente,
            String url,
            String descripcion,
            String protocolo,
            String formato,
            String wsdl,
            String version,
            String estado) {

        return jdbcTemplate.update(
                """
                UPDATE servicios_registro
                SET url = ?, descripcion = ?, protocolo = ?, formato = ?, wsdl = ?, version = ?, estado = ?
                WHERE LOWER(nombre) = LOWER(?)
                """,
                url,
                descripcion,
                protocolo,
                formato,
                wsdl,
                version,
                estado,
                nombreExistente);
    }

    private static ServicioRegistrado mapear(ResultSet rs, int rowNum) throws SQLException {
        Timestamp ts = rs.getTimestamp("fecha_registro");
        LocalDateTime fecha = ts != null ? ts.toLocalDateTime() : null;
        return new ServicioRegistrado(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("url"),
                rs.getString("descripcion"),
                rs.getString("protocolo"),
                rs.getString("formato"),
                rs.getString("wsdl"),
                rs.getString("version"),
                rs.getString("estado"),
                fecha);
    }
}
