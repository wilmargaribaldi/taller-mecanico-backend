package pe.edu.taller.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pe.edu.taller.config.ErrorSeguridad;
import pe.edu.taller.config.SecurityConfig;
import pe.edu.taller.service.AuthService;
import pe.edu.taller.service.ClienteService;
import pe.edu.taller.service.OrdenService;
import pe.edu.taller.service.RepuestoService;
import pe.edu.taller.service.ServicioService;
import pe.edu.taller.service.UsuarioDetailsService;
import pe.edu.taller.service.UsuarioService;
import pe.edu.taller.service.VehiculoService;

/**
 * Cada endpoint contra cada rol, con tokens que pasan por el conversor real de roles de SecurityConfig:
 * sin token o con token inválido -> 401; rol sin permiso -> 403; rol con permiso -> ni 401 ni 403.
 * Al sumar un endpoint nuevo hay que agregarlo a ENDPOINTS.
 */
@WebMvcTest({AuthController.class, ClienteController.class, VehiculoController.class, ServicioController.class,
        RepuestoController.class, UsuarioController.class, OrdenController.class, CotizacionController.class})
@Import({SecurityConfig.class, ErrorSeguridad.class})
class PermisosPorEndpointTest {

    private static final String ADMIN = "ADMINISTRADOR";
    private static final String RECEP = "RECEPCIONISTA";
    private static final String MEC = "MECANICO";
    private static final List<String> ROLES = List.of(ADMIN, RECEP, MEC);

    private static final Set<String> TODOS = Set.of(ADMIN, RECEP, MEC);
    private static final Set<String> ADMIN_Y_RECEP = Set.of(ADMIN, RECEP);
    private static final Set<String> ADMIN_Y_MEC = Set.of(ADMIN, MEC);
    private static final Set<String> SOLO_ADMIN = Set.of(ADMIN);

    private record Endpoint(String metodo, String ruta, Set<String> permitidos) {
    }

    private static final List<Endpoint> ENDPOINTS = List.of(
            new Endpoint("GET", "/api/auth/me", TODOS),
            new Endpoint("GET", "/api/clientes", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/clientes/1", ADMIN_Y_RECEP),
            new Endpoint("POST", "/api/clientes", ADMIN_Y_RECEP),
            new Endpoint("PUT", "/api/clientes/1", ADMIN_Y_RECEP),
            new Endpoint("DELETE", "/api/clientes/1", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/clientes/1/vehiculos", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/clientes/1/ordenes", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/vehiculos", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/vehiculos/1", ADMIN_Y_RECEP),
            new Endpoint("POST", "/api/vehiculos", ADMIN_Y_RECEP),
            new Endpoint("PUT", "/api/vehiculos/1", ADMIN_Y_RECEP),
            new Endpoint("DELETE", "/api/vehiculos/1", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/servicios", TODOS),
            new Endpoint("POST", "/api/servicios", SOLO_ADMIN),
            new Endpoint("PUT", "/api/servicios/1", SOLO_ADMIN),
            new Endpoint("DELETE", "/api/servicios/1", SOLO_ADMIN),
            new Endpoint("GET", "/api/repuestos", TODOS),
            new Endpoint("GET", "/api/repuestos/1", TODOS),
            new Endpoint("POST", "/api/repuestos", SOLO_ADMIN),
            new Endpoint("PUT", "/api/repuestos/1", SOLO_ADMIN),
            new Endpoint("DELETE", "/api/repuestos/1", SOLO_ADMIN),
            new Endpoint("GET", "/api/usuarios", SOLO_ADMIN),
            new Endpoint("GET", "/api/usuarios/1", SOLO_ADMIN),
            new Endpoint("POST", "/api/usuarios", SOLO_ADMIN),
            new Endpoint("PUT", "/api/usuarios/1", SOLO_ADMIN),
            new Endpoint("DELETE", "/api/usuarios/1", SOLO_ADMIN),
            new Endpoint("GET", "/api/usuarios/mecanicos", ADMIN_Y_RECEP),
            new Endpoint("POST", "/api/ordenes", ADMIN_Y_RECEP),
            new Endpoint("GET", "/api/ordenes", TODOS),
            new Endpoint("GET", "/api/ordenes/1", TODOS),
            new Endpoint("PUT", "/api/ordenes/1", ADMIN_Y_RECEP),
            new Endpoint("PATCH", "/api/ordenes/1/estado", TODOS),
            new Endpoint("GET", "/api/ordenes/1/historial", TODOS),
            new Endpoint("PATCH", "/api/ordenes/1/diagnostico", ADMIN_Y_MEC),
            new Endpoint("POST", "/api/ordenes/1/repuestos", TODOS),
            new Endpoint("DELETE", "/api/ordenes/1/repuestos/1", TODOS),
            new Endpoint("PATCH", "/api/ordenes/1/anular", SOLO_ADMIN),
            new Endpoint("GET", "/api/ordenes/1/cotizaciones", ADMIN_Y_RECEP),
            new Endpoint("POST", "/api/ordenes/1/cotizaciones", ADMIN_Y_RECEP),
            new Endpoint("PATCH", "/api/cotizaciones/1", ADMIN_Y_RECEP));

    @Autowired
    MockMvc mvc;

    @MockBean
    JwtDecoder jwtDecoder;
    // El @WebMvcTest no carga los @Service; sin un UserDetailsService el AuthenticationManager no tiene proveedores.
    @MockBean
    UsuarioDetailsService usuarioDetailsService;
    @MockBean
    AuthService authService;
    @MockBean
    ClienteService clienteService;
    @MockBean
    VehiculoService vehiculoService;
    @MockBean
    OrdenService ordenService;
    @MockBean
    ServicioService servicioService;
    @MockBean
    RepuestoService repuestoService;
    @MockBean
    UsuarioService usuarioService;

    @BeforeEach
    void tokens() {
        Instant ahora = Instant.now();
        for (String rol : ROLES) {
            when(jwtDecoder.decode("token-" + rol)).thenReturn(Jwt.withTokenValue("token-" + rol)
                    .header("alg", "HS256").subject(rol.toLowerCase() + "@taller.pe")
                    .claim("roles", List.of(rol)).issuedAt(ahora).expiresAt(ahora.plusSeconds(600)).build());
        }
        when(jwtDecoder.decode("malo")).thenThrow(new BadJwtException("firma inválida"));
        when(jwtDecoder.decode("vencido")).thenThrow(new BadJwtException("expirado"));
    }

    private ResultActions llamar(Endpoint e, String token) throws Exception {
        var peticion = request(HttpMethod.valueOf(e.metodo()), e.ruta())
                .contentType(MediaType.APPLICATION_JSON).content("{}");
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    static Stream<Endpoint> endpoints() {
        return ENDPOINTS.stream();
    }

    static Stream<Arguments> endpointsPorRol() {
        return ENDPOINTS.stream().flatMap(e -> ROLES.stream().map(r -> Arguments.of(e, r)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    void sinTokenDevuelve401(Endpoint e) throws Exception {
        llamar(e, null).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endpoints")
    void tokenInvalidoOVencidoDevuelve401(Endpoint e) throws Exception {
        llamar(e, "malo").andExpect(status().isUnauthorized());
        llamar(e, "vencido").andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "{0} como {1}")
    @MethodSource("endpointsPorRol")
    void cadaRolEntraSoloDondeLeCorresponde(Endpoint e, String rol) throws Exception {
        ResultActions r = llamar(e, "token-" + rol);
        if (e.permitidos().contains(rol)) {
            int codigo = r.andReturn().getResponse().getStatus();
            assertThat(codigo).as("%s %s como %s", e.metodo(), e.ruta(), rol).isNotIn(401, 403);
        } else {
            r.andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        }
    }

    @Test
    void loginEsPublico() throws Exception {
        // Cuerpo vacío: llega al controlador y falla por validación (400), no por sesión.
        mvc.perform(request(HttpMethod.POST, "/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rutaInexistenteSinTokenDevuelve401() throws Exception {
        mvc.perform(request(HttpMethod.GET, "/api/no-existe")).andExpect(status().isUnauthorized());
    }
}
