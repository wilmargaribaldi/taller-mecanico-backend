package pe.edu.taller.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** Qué direcciones piden token y qué rol puede entrar a cada una. */
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRADOR";
    private static final String RECEPCION = "RECEPCIONISTA";
    private static final String MECANICO = "MECANICO";

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, ErrorSeguridad errores) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(errores).accessDeniedHandler(errores))
                .authorizeHttpRequests(reglas -> reglas
                        // Libres: el login y la página de errores (si no, un 404 se vería como 401).
                        .requestMatchers("/api/auth/login", "/error").permitAll()
                        .requestMatchers("/api/clientes/**", "/api/vehiculos/**").hasAnyRole(ADMIN, RECEPCION)
                        // Catálogos: leer cualquier usuario con sesión; crear, editar y desactivar solo el Administrador.
                        .requestMatchers(HttpMethod.GET, "/api/servicios/**", "/api/repuestos/**").authenticated()
                        .requestMatchers("/api/servicios/**", "/api/repuestos/**").hasRole(ADMIN)
                        // La Recepcionista elige mecánico al crear órdenes; va antes de la regla general de usuarios.
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/mecanicos").hasAnyRole(ADMIN, RECEPCION)
                        .requestMatchers("/api/usuarios/**").hasRole(ADMIN)
                        // El Mecánico no crea ni edita órdenes; qué órdenes puede ver lo controla OrdenService.
                        .requestMatchers(HttpMethod.POST, "/api/ordenes").hasAnyRole(ADMIN, RECEPCION)
                        .requestMatchers(HttpMethod.PUT, "/api/ordenes/*").hasAnyRole(ADMIN, RECEPCION)
                        .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/diagnostico").hasAnyRole(ADMIN, MECANICO)
                        .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/anular").hasRole(ADMIN)
                        .requestMatchers("/api/ordenes/*/cotizaciones", "/api/cotizaciones/**")
                        .hasAnyRole(ADMIN, RECEPCION)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(leerRoles()))
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores));
        return http.build();
    }

    /** Toma la lista "roles" del token y la convierte en ROLE_... */
    private JwtAuthenticationConverter leerRoles() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(roles);
        return convertidor;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    /** Permite las llamadas desde Angular. */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:4200"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", cors);
        return fuente;
    }
}
