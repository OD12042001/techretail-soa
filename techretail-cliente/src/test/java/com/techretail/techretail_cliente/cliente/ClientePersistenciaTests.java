package com.techretail.techretail_cliente.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistencia real contra las migraciones de la V1 (H2 en modo PostgreSQL):
 * la entidad mapea todas las columnas y las unicidades de email/documento las
 * garantiza la base, no solo el servicio.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ClientePersistenciaTests {

    @Autowired
    private ClienteRepository clientes;

    @Test
    void guardaYRecuperaTodasLasColumnasDeLaV1() {
        Cliente guardado = clientes.saveAndFlush(cliente("persistencia@techretail.pe", "90000001"));

        Cliente recuperado = clientes.findById(guardado.getId()).orElseThrow();

        assertThat(recuperado.getNombres()).isEqualTo("Cliente de prueba");
        assertThat(recuperado.getTipoDocumento()).isEqualTo("DNI");
        assertThat(recuperado.getNumeroDocumento()).isEqualTo("90000001");
        assertThat(recuperado.getEmail()).isEqualTo("persistencia@techretail.pe");
        assertThat(recuperado.getTelefono()).isEqualTo("999888777");
        assertThat(recuperado.getDireccion()).isEqualTo("Av. Siempre 123");
        assertThat(recuperado.getCiudad()).isEqualTo("Lima");
        assertThat(recuperado.getEstado()).isEqualTo("ACTIVO");
        assertThat(recuperado.getFechaRegistro())
                .as("fecha_registro es NOT NULL y la completa @PrePersist")
                .isNotNull();
    }

    @Test
    void laV1RechazaUnEmailDuplicado() {
        clientes.saveAndFlush(cliente("unico@techretail.pe", "90000002"));

        assertThatThrownBy(() -> clientes.saveAndFlush(cliente("unico@techretail.pe", "90000003")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void laV1RechazaUnNumeroDeDocumentoDuplicado() {
        clientes.saveAndFlush(cliente("documento.unico@techretail.pe", "90000004"));

        assertThatThrownBy(() -> clientes.saveAndFlush(cliente("otro@techretail.pe", "90000004")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static Cliente cliente(String email, String documento) {
        Cliente cliente = new Cliente();
        cliente.setNombres("Cliente de prueba");
        cliente.setTipoDocumento("DNI");
        cliente.setNumeroDocumento(documento);
        cliente.setEmail(email);
        cliente.setTelefono("999888777");
        cliente.setDireccion("Av. Siempre 123");
        cliente.setCiudad("Lima");
        return cliente;
    }
}
