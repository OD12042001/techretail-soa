package com.techretail.techretail_autenticacion;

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

    public static String bearer(String rol, String secreto, String emisor, long idUsuario, Long idCliente) {
        return "Bearer " + construir(rol, secreto, emisor, idUsuario, idCliente, 30);
    }

    public static String bearerExpirado(String rol, String secreto, String emisor, long idUsuario) {
        return "Bearer " + construir(rol, secreto, emisor, idUsuario, null, -5);
    }

    private static String construir(String rol, String secreto, String emisor, long idUsuario, Long idCliente,
            long minutos) {
        Instant ahora = Instant.now();
        var constructor = Jwts.builder()
                .setSubject("usuario@techretail.pe")
                .claim("rol", rol)
                .claim("idUsuario", idUsuario)
                .setIssuer(emisor)
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(minutos, ChronoUnit.MINUTES)));
        if (idCliente != null) {
            constructor.claim("idCliente", idCliente);
        }
        return constructor
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }
}
