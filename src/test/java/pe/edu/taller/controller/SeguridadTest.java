package pe.edu.taller.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.config.ErrorSeguridad;
import pe.edu.taller.config.SecurityConfig;
import pe.edu.taller.service.ClienteService;
import pe.edu.taller.service.OrdenService;
import pe.edu.taller.service.RepuestoService;
import pe.edu.taller.service.ServicioService;
import pe.edu.taller.service.UsuarioDetailsService;
import pe.edu.taller.service.UsuarioService;
import pe.edu.taller.service.VehiculoService;

/** Qué rol entra a qué endpoint, con la configuración real de seguridad. */
@WebMvcTest({ClienteController.class, VehiculoController.class, ServicioController.class,
        RepuestoController.class, UsuarioController.class})
@Import({SecurityConfig.class, ErrorSeguridad.class})
class SeguridadTest {

    private static final String SERVICIO = """
            {"nombre":"Cambio de aceite","precioBase":80}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    JwtDecoder jwtDecoder;
    // El @WebMvcTest no carga los @Service; sin un UserDetailsService el AuthenticationManager del contexto no tiene proveedores.
    @MockBean
    UsuarioDetailsService usuarioDetailsService;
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

    @Test
    void sinTokenDevuelve401ConFormatoDeError() throws Exception {
        mvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void tokenInvalidoOVencidoDevuelve401() throws Exception {
        when(jwtDecoder.decode("vencido")).thenThrow(new BadJwtException("expirado"));

        mvc.perform(get("/api/clientes").header("Authorization", "Bearer vencido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "MECANICO")
    void mecanicoNoEntraAClientesNiVehiculos() throws Exception {
        mvc.perform(get("/api/clientes")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(get("/api/vehiculos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MECANICO")
    void mecanicoPuedeLeerElCatalogo() throws Exception {
        mvc.perform(get("/api/servicios")).andExpect(status().isOk());
        mvc.perform(get("/api/repuestos")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void recepcionistaEntraAClientesPeroNoEscribeElCatalogo() throws Exception {
        mvc.perform(get("/api/clientes")).andExpect(status().isOk());
        mvc.perform(post("/api/servicios").contentType(MediaType.APPLICATION_JSON).content(SERVICIO))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void administradorEscribeElCatalogo() throws Exception {
        mvc.perform(post("/api/servicios").contentType(MediaType.APPLICATION_JSON).content(SERVICIO))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = {"RECEPCIONISTA"})
    void soloElAdministradorEntraAUsuarios() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isForbidden());
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "MECANICO")
    void mecanicoTampocoEntraAUsuarios() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios/mecanicos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RECEPCIONISTA")
    void recepcionistaLeeLosMecanicosPeroNoElResto() throws Exception {
        mvc.perform(get("/api/usuarios/mecanicos")).andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/1")).andExpect(status().isForbidden());
    }
}
