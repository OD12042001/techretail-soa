package com.techretail.techretail_inventario.seguridad;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy;

/**
 * Seguridad en profundidad del inventario: el gateway ya filtra por rol, pero
 * este servicio valida el JWT por si mismo y exige ADMIN o EMPLEADO en sus
 * rutas de negocio. Stateless, sin formulario ni HTTP Basic.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain inventarioSecurityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(cabeceras -> cabeceras
                        .frameOptions(marco -> marco.deny())
                        .crossOriginResourcePolicy(corp -> corp.policy(CrossOriginResourcePolicy.SAME_ORIGIN)))
                .authorizeHttpRequests(autorizacion -> autorizacion
                        // El error dispatch interno (sendError -> /error) no atraviesa el
                        // filtro JWT; sin esta excepcion un 400/404 real se respondia como 401.
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/api/inventario/**")
                        .hasAnyRole(Rol.ADMIN.name(), Rol.EMPLEADO.name())
                        // Las rutas /internal/** se incorporan en P3 con X-Service-Key (D3).
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(new RestAuthenticationEntryPoint())
                        .accessDeniedHandler(new RestAccessDeniedHandler()))
                .addFilterAfter(new JwtAuthenticationFilter(jwtService), SecurityContextHolderFilter.class);

        return http.build();
    }
}
