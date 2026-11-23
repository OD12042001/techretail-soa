package com.techretail.techretail_pago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Seguridad en profundidad: health publico, JWT propio y reglas de rol. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadTests {

    @Autowired
    private MockMvc mockMvc;

    @Value("${techretail.security.jwt.secret}")
    private String secreto;

    @Value("${techretail.security.jwt.issuer}")
    private String emisor;

    private String token(String rol) {
        return TokensDePrueba.bearer(rol, secreto, emisor, 1);
    }

    @Test
    void laSaludEsPublicaYTraeCorp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cross-Origin-Resource-Policy", "same-origin"));
    }

    @Test
    void laRutaProtegidaSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/pagos/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void unTokenValidoConRolPermitidoNoEsRechazado() throws Exception {
        // Id inexistente a proposito: el token pasa la cadena y el controlador
        // responde 404 sin depender de los datos que dejaron otras pruebas.
        mockMvc.perform(get("/api/pagos/{id}", 999_999L)
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unTokenFirmadoConOtroSecretoDevuelve401() throws Exception {
        String ajeno = TokensDePrueba.bearer("CLIENTE", TokensDePrueba.SECRETO_AJENO, emisor, 1);
        mockMvc.perform(get("/api/pagos/1")
                .header(HttpHeaders.AUTHORIZATION, ajeno))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unRolNoPermitidoDevuelve403() throws Exception {
        mockMvc.perform(get("/api/pagos/1")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}