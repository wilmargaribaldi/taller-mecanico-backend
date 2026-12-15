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

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.dto.RepuestoResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.RepuestoService;

@WebMvcTest(RepuestoController.class)
@ComoAdministrador
class RepuestoControllerTest {

    private static final String VALIDO = """
            {"codigo":"FLT-01","nombre":"Filtro","stock":10,"stockMinimo":3,"precioVenta":25.50}""";

    private static final RepuestoResponse RESPUESTA = new RepuestoResponse(
            1L, "FLT-01", "Filtro", null, 2, 3, new BigDecimal("25.50"), true);

    @Autowired
    MockMvc mvc;

    @MockBean
    RepuestoService repuestoService;

    @Test
    void listarConStockBajoDevuelve200() throws Exception {
        when(repuestoService.listar(eq("fil"), eq(null), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(RESPUESTA)));

        mvc.perform(get("/api/repuestos?buscar=fil&stockBajo=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigo").value("FLT-01"));
    }

    @Test
    void repuestoInexistenteDevuelve404() throws Exception {
        when(repuestoService.obtener(9L)).thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(get("/api/repuestos/9")).andExpect(status().isNotFound());
    }

    @Test
    void postValidoDevuelve201() throws Exception {
        when(repuestoService.crear(any())).thenReturn(RESPUESTA);

        mvc.perform(post("/api/repuestos").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void postConStockNegativoDevuelve400() throws Exception {
        String malo = VALIDO.replace("\"stock\":10", "\"stock\":-1");

        mvc.perform(post("/api/repuestos").contentType(MediaType.APPLICATION_JSON).content(malo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles[0]").exists());
    }

    @Test
    void codigoRepetidoDevuelve409() throws Exception {
        when(repuestoService.crear(any())).thenThrow(ApiException.conflicto("Código repetido"));

        mvc.perform(post("/api/repuestos").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Código repetido"));
    }

    @Test
    void deleteDesactivaYDevuelve204() throws Exception {
        mvc.perform(delete("/api/repuestos/1")).andExpect(status().isNoContent());

        verify(repuestoService).desactivar(1L);
    }

    @Test
    void deleteDeRepuestoInexistenteDevuelve404() throws Exception {
        doThrow(ApiException.noEncontrado("No existe")).when(repuestoService).desactivar(9L);

        mvc.perform(delete("/api/repuestos/9")).andExpect(status().isNotFound());
    }
}
