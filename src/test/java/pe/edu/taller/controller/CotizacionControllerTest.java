package pe.edu.taller.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.service.OrdenService;

@WebMvcTest(CotizacionController.class)
@ComoAdministrador
class CotizacionControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    OrdenService ordenService;

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"estado\":\"APROBADA\"}", "{\"medio\":\"CORREO\"}",
            "{\"estado\":\"PENDIENTE\",\"medio\":\"CORREO\"}", "{\"estado\":\"APROBADA\",\"medio\":\"FAX\"}"})
    void respuestaInvalidaDevuelve400(String cuerpo) throws Exception {
        mvc.perform(patch("/api/cotizaciones/1").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ordenService);
    }
}
