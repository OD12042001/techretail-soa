package com.techretail.techretail_cliente.cliente;

import org.springframework.data.jpa.repository.JpaRepository;

/** Repositorio de clientes; las unicidades las garantiza la V1 de db_cliente. */
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNumeroDocumento(String numeroDocumento);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByNumeroDocumentoAndIdNot(String numeroDocumento, Long id);
}
