package com.techretail.techretail_gateway.config;

import com.techretail.techretail_gateway.security.JwtAuthenticationFilter;
import com.techretail.techretail_gateway.security.JwtProperties;
import com.techretail.techretail_gateway.security.JwtService;
import com.techretail.techretail_gateway.security.RestAccessDeniedHandler;
import com.techretail.techretail_gateway.security.RestAuthenticationEntryPoint;
import com.techretail.techretail_gateway.security.Rol;
import com.techretail.techretail_gateway.security.ServiceKeyFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy;

/**
 * Politica de seguridad del BUS (punto unico de entrada).
 *
 * <p>Reglas alineadas con Avance2 8.3. La autenticacion es stateless por
 * Bearer token: no hay sesion, ni formulario de login, ni HTTP Basic, y CSRF
 * esta deshabilitado porque no existe cookie de sesion que proteger.</p>
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    SecurityFilterChain gatewaySecurityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            @Value("${techretail.internal.service-key}") String serviceKey) throws Exception {
        String admin = Rol.ADMIN.name();
        String empleado = Rol.EMPLEADO.name();
        String cliente = Rol.CLIENTE.name();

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
                        // Infraestructura publica (MonitoreoService consulta salud).
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        // Autenticacion: unico camino de negocio sin JWT.
                        .requestMatchers(HttpMethod.POST, "/api/auth/**").permitAll()
                        // Descubrimiento UDDI (find publico; publish restringido a ADMIN o X-Service-Key).
                        .requestMatchers(HttpMethod.GET, "/api/registro/servicios", "/api/registro/servicios/**").permitAll()
                        .requestMatchers("/api/registro/**").hasAnyRole(admin, ServiceKeyFilter.ROL_SERVICIO)
                        // Catalogo: lectura publica, escritura solo ADMIN.
                        .requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                        .requestMatchers("/api/productos/**").hasRole(admin)
                        // Gestion de usuarios y roles: estrictamente ADMIN (D13).
                        .requestMatchers("/api/usuarios/**").hasRole(admin)
                        // Recursos con rol especifico.
                        .requestMatchers("/api/pagos/**").hasAnyRole(admin, cliente)
                        .requestMatchers("/api/inventario/**").hasAnyRole(admin, empleado)
                        .requestMatchers("/api/monitoreo/**", "/api/auditoria/**").hasAnyRole(admin, empleado)
                        .requestMatchers("/api/facturacion/**").hasAnyRole(admin, empleado)
                        .requestMatchers("/ws/facturacion", "/ws/facturacion/**", "/ws/facturacion.wsdl")
                        .hasAnyRole(admin, empleado)
                        // Simetria con techretail-pedido: cambio administrativo de estado.
                        .requestMatchers(HttpMethod.PUT, "/api/pedidos/*/estado").hasAnyRole(admin, empleado)
                        // Recursos que exigen estar autenticado (ownership en el microservicio).
                        .requestMatchers("/api/clientes/**", "/api/pedidos/**", "/api/notificaciones/**")
                        .authenticated()
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(new RestAuthenticationEntryPoint())
                        .accessDeniedHandler(new RestAccessDeniedHandler()))
                .addFilterAfter(new JwtAuthenticationFilter(jwtService), SecurityContextHolderFilter.class)
                .addFilterBefore(new ServiceKeyFilter(serviceKey), AuthorizationFilter.class);

        return http.build();
    }
}
