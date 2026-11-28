package com.techretail.techretail_facturacion_sunat;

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
        mockMvc.perform(post("/ws/facturacion"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void unTokenValidoConRolPermitidoNoEsRechazado() throws Exception {
        int estado = mockMvc.perform(post("/ws/facturacion")
                .header(HttpHeaders.AUTHORIZATION, token("EMPLEADO")))
                .andReturn().getResponse().getStatus();
        assertThat(estado).isNotIn(401, 403);
    }

    @Test
    void unTokenFirmadoConOtroSecretoDevuelve401() throws Exception {
        String ajeno = TokensDePrueba.bearer("EMPLEADO", TokensDePrueba.SECRETO_AJENO, emisor, 1);
        mockMvc.perform(post("/ws/facturacion")
                .header(HttpHeaders.AUTHORIZATION, ajeno))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unRolNoPermitidoDevuelve403() throws Exception {
        mockMvc.perform(post("/ws/facturacion")
                .header(HttpHeaders.AUTHORIZATION, token("CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}