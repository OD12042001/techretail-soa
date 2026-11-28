package com.techretail.techretail_cliente;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/** Fabrica de JWT firmados con HS256 para las pruebas de seguridad. */
public final class TokensDePrueba {

    public static final String SECRETO_AJENO = "secreto-ajeno-de-pruebas-con-mas-de-32-bytes-para-hs256";

    private TokensDePrueba() {
    }

    public static String bearer(String rol, String secreto, String emisor, long minutos) {
        return bearer(rol, secreto, emisor, minutos, null);
    }

    public static String bearer(String rol, String secreto, String emisor, long minutos, Long idCliente) {
        Instant ahora = Instant.now();
        var constructor = Jwts.builder()
                .setSubject("usuario@techretail.pe")
                .claim("rol", rol)
                .claim("idUsuario", 1L)
                .setIssuer(emisor)
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(minutos, ChronoUnit.MINUTES)));
        if (idCliente != null) {
            constructor.claim("idCliente", idCliente);
        }
        return "Bearer " + constructor
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }
}
