package pe.edu.taller.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.UsuarioResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.UsuarioService;

@WebMvcTest(UsuarioController.class)
@ComoAdministrador
class UsuarioControllerTest {

    private static final String VALIDO = """
            {"nombre":"Ana","correo":"ana@taller.com","password":"secreto123","rolId":2}""";

    private static final UsuarioResponse RESPUESTA =
            new UsuarioResponse(1L, "Ana", "ana@taller.com", "MECANICO", true);

    @Autowired
    MockMvc mvc;

    @MockBean
    UsuarioService usuarioService;

    @Test
    void listarDevuelve200SinContrasena() throws Exception {
        when(usuarioService.listar(eq("ana"), eq("MECANICO"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(RESPUESTA)));

        mvc.perform(get("/api/usuarios?buscar=ana&rol=MECANICO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].correo").value("ana@taller.com"))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    @Test
    void mecanicosDevuelve200ConIdYNombre() throws Exception {
        when(usuarioService.listarMecanicos()).thenReturn(List.of(new MecanicoResponse(5L, "Ana")));

        mvc.perform(get("/api/usuarios/mecanicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].nombre").value("Ana"))
                .andExpect(jsonPath("$[0].correo").doesNotExist());
    }

    @Test
    void postValidoDevuelve201() throws Exception {
        when(usuarioService.crear(any())).thenReturn(RESPUESTA);

        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void postConContrasenaCortaOCorreoMalDevuelve400() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replace("secreto123", "corta")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replace("ana@taller.com", "no-es-correo")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void correoRepetidoDevuelve409() throws Exception {
        when(usuarioService.crear(any())).thenThrow(ApiException.conflicto("Correo repetido"));

        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Correo repetido"));
    }

    @Test
    void usuarioInexistenteDevuelve404() throws Exception {
        when(usuarioService.obtener(9L)).thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(get("/api/usuarios/9")).andExpect(status().isNotFound());
    }

    @Test
    void deleteDesactivaPasandoElCorreoDelToken() throws Exception {
        // @WithMockUser: el nombre por defecto es "user".
        mvc.perform(delete("/api/usuarios/1")).andExpect(status().isNoContent());

        verify(usuarioService).desactivar(1L, "user");
    }

    @Test
    void deleteDeUnoMismoDevuelve409() throws Exception {
        doThrow(ApiException.conflicto("No puedes")).when(usuarioService).desactivar(1L, "user");

        mvc.perform(delete("/api/usuarios/1")).andExpect(status().isConflict());
    }
}
