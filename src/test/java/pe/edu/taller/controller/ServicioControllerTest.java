package pe.edu.taller.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.dto.ServicioResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.ServicioService;

@WebMvcTest(ServicioController.class)
@ComoAdministrador
class ServicioControllerTest {

    private static final String VALIDO = """
            {"nombre":"Cambio de aceite","descripcion":"Aceite y filtro","precioBase":80.00}""";

    private static final ServicioResponse RESPUESTA = new ServicioResponse(
            1, "Cambio de aceite", "Aceite y filtro", new BigDecimal("80.00"), true);

    @Autowired
    MockMvc mvc;

    @MockBean
    ServicioService servicioService;

    @Test
    void listarDevuelve200() throws Exception {
        when(servicioService.listar("acei")).thenReturn(List.of(RESPUESTA));

        mvc.perform(get("/api/servicios?buscar=acei"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("Cambio de aceite"));
    }

    @Test
    void postValidoDevuelve201() throws Exception {
        when(servicioService.crear(any())).thenReturn(RESPUESTA);

        mvc.perform(post("/api/servicios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void postConPrecioCeroDevuelve400() throws Exception {
        String malo = VALIDO.replace("80.00", "0");

        mvc.perform(post("/api/servicios").contentType(MediaType.APPLICATION_JSON).content(malo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0]").exists());
    }

    @Test
    void nombreRepetidoDevuelve409() throws Exception {
        when(servicioService.crear(any())).thenThrow(ApiException.conflicto("Nombre repetido"));

        mvc.perform(post("/api/servicios").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Nombre repetido"));
    }

    @Test
    void putValidoDevuelve200() throws Exception {
        when(servicioService.actualizar(any(), any())).thenReturn(RESPUESTA);

        mvc.perform(put("/api/servicios/1").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isOk());
    }

    @Test
    void putDeServicioInexistenteDevuelve404() throws Exception {
        when(servicioService.actualizar(any(), any())).thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(put("/api/servicios/9").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDesactivaYDevuelve204() throws Exception {
        mvc.perform(delete("/api/servicios/1")).andExpect(status().isNoContent());

        verify(servicioService).desactivar(1);
    }

    @Test
    void deleteDeServicioInexistenteDevuelve404() throws Exception {
        doThrow(ApiException.noEncontrado("No existe")).when(servicioService).desactivar(9);

        mvc.perform(delete("/api/servicios/9")).andExpect(status().isNotFound());
    }
}
