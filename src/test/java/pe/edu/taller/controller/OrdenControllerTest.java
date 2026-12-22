package pe.edu.taller.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.service.OrdenService;

@WebMvcTest(OrdenController.class)
@ComoAdministrador
class OrdenControllerTest {

    private static final String VALIDA = """
            {"vehiculoId":1,"mecanicoId":3,"kilometraje":1000,"fallaReportada":"El motor hace ruido",
             "prioridad":"NORMAL","fechaEntregaEst":"2099-01-01","servicios":[{"servicioId":1}]}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    OrdenService ordenService;

    @Test
    void postValidoDevuelve201() throws Exception {
        mvc.perform(post("/api/ordenes").contentType(MediaType.APPLICATION_JSON).content(VALIDA))
                .andExpect(status().isCreated());
    }

    @Test
    void postSinServiciosDevuelve400YNoCreaNada() throws Exception {
        String mala = VALIDA.replace("[{\"servicioId\":1}]", "[]");

        mvc.perform(post("/api/ordenes").contentType(MediaType.APPLICATION_JSON).content(mala))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ordenService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"monto\":0}", "{\"monto\":-5}", "{\"monto\":10.555}", "{\"monto\":100000000}"})
    void montoInvalidoDevuelve400(String cuerpo) throws Exception {
        mvc.perform(post("/api/ordenes/1/cotizaciones").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ordenService);
    }

    @Test
    void listarLeeLasFechasEnFormatoIso() throws Exception {
        mvc.perform(get("/api/ordenes?desde=2026-12-01&hasta=2026-12-31")).andExpect(status().isOk());

        verify(ordenService).listar(eq(null), eq(null), eq(null), eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2026, 12, 31)), any(Pageable.class), eq("user"));
    }
}
