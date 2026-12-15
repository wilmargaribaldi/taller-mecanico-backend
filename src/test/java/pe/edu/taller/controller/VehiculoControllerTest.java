package pe.edu.taller.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.VehiculoService;

@WebMvcTest(VehiculoController.class)
@ComoAdministrador
class VehiculoControllerTest {

    private static final String VALIDO = """
            {"clienteId":1,"placa":"ABC-123","marca":"Toyota","modelo":"Yaris","anio":2020}""";

    private static final VehiculoResponse RESPUESTA =
            new VehiculoResponse(5L, 1L, "Ana", "ABC-123", "Toyota", "Yaris", 2020, null, null);

    @Autowired
    MockMvc mvc;

    @MockBean
    VehiculoService vehiculoService;

    @Test
    void listarPorPlacaDevuelve200() throws Exception {
        when(vehiculoService.listar(eq("abc"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(RESPUESTA)));

        mvc.perform(get("/api/vehiculos?placa=abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].placa").value("ABC-123"))
                .andExpect(jsonPath("$.content[0].clienteNombres").value("Ana"));
    }

    @Test
    void vehiculoInexistenteDevuelve404() throws Exception {
        when(vehiculoService.obtener(9L)).thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(get("/api/vehiculos/9")).andExpect(status().isNotFound());
    }

    @Test
    void postValidoDevuelve201() throws Exception {
        when(vehiculoService.crear(any())).thenReturn(RESPUESTA);

        mvc.perform(post("/api/vehiculos").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void postSinPlacaDevuelve400() throws Exception {
        String malo = VALIDO.replace("ABC-123", " ");

        mvc.perform(post("/api/vehiculos").contentType(MediaType.APPLICATION_JSON).content(malo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0]").exists());
    }

    @Test
    void putConPlacaRepetidaDevuelve409() throws Exception {
        when(vehiculoService.actualizar(eq(5L), any())).thenThrow(ApiException.conflicto("Placa repetida"));

        mvc.perform(put("/api/vehiculos/5").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Placa repetida"));
    }

    @Test
    void deleteDevuelve204() throws Exception {
        mvc.perform(delete("/api/vehiculos/5")).andExpect(status().isNoContent());
    }

    @Test
    void deleteDeVehiculoConOrdenesDevuelve409() throws Exception {
        doThrow(ApiException.conflicto("tiene órdenes")).when(vehiculoService).eliminar(5L);

        mvc.perform(delete("/api/vehiculos/5")).andExpect(status().isConflict());
    }
}
