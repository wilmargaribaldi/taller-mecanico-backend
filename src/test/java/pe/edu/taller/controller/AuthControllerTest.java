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
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.config.ErrorSeguridad;
import pe.edu.taller.config.SecurityConfig;
import pe.edu.taller.dto.LoginRequest;
import pe.edu.taller.dto.LoginResponse;
import pe.edu.taller.dto.UsuarioActual;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.AuthService;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, ErrorSeguridad.class})
class AuthControllerTest {

    private static final String VALIDO = """
            {"correo":"admin@taller.pe","password":"Admin123!"}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    JwtDecoder jwtDecoder;

    @MockBean
    AuthService authService;

    // El login es público: ningún test de login tiene sesión.
    @Test
    void loginCorrectoDevuelve200ConToken() throws Exception {
        when(authService.login(new LoginRequest("admin@taller.pe", "Admin123!")))
                .thenReturn(new LoginResponse("tok", "Administrador", "ADMINISTRADOR"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
    }

    @Test
    void loginSinCamposDevuelve400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginConCredencialesMalasDevuelve401ConFormatoDeError() throws Exception {
        when(authService.login(new LoginRequest("admin@taller.pe", "Admin123!")))
                .thenThrow(ApiException.noAutorizado("Credenciales incorrectas"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensaje").value("Credenciales incorrectas"));
    }

    @Test
    @WithMockUser(username = "admin@taller.pe", roles = "RECEPCIONISTA")
    void meDevuelveElUsuarioDelToken() throws Exception {
        when(authService.actual("admin@taller.pe"))
                .thenReturn(new UsuarioActual(1L, "Administrador", "admin@taller.pe", "ADMINISTRADOR"));

        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("admin@taller.pe"));
    }
}
