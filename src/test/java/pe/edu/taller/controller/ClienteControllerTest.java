package pe.edu.taller.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.data.util.TypeInformation;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.dto.ClienteResponse;
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.service.ClienteService;
import pe.edu.taller.service.OrdenService;
import pe.edu.taller.service.VehiculoService;

@WebMvcTest(ClienteController.class)
@ComoAdministrador
class ClienteControllerTest {

    private static final String VALIDO = """
            {"tipoDocumento":"DNI","numeroDocumento":"12345678","nombres":"Ana","telefono":"987654321"}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    ClienteService clienteService;

    @MockBean
    VehiculoService vehiculoService;

    @MockBean
    OrdenService ordenService;

    @Test
    void vehiculosDelClienteDevuelve200() throws Exception {
        when(vehiculoService.listarPorCliente(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new VehiculoResponse(5L, 1L, "Ana", "ABC-123", "Toyota", "Yaris", 2020, null, null))));

        mvc.perform(get("/api/clientes/1/vehiculos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].placa").value("ABC-123"));
    }

    @Test
    void vehiculosDeClienteInexistenteDevuelve404() throws Exception {
        when(vehiculoService.listarPorCliente(eq(9L), any(Pageable.class)))
                .thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(get("/api/clientes/9/vehiculos")).andExpect(status().isNotFound());
    }

    @Test
    void ordenesDelClienteDevuelve200() throws Exception {
        when(ordenService.listarPorCliente(eq(1L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(
                new OrdenResumenResponse(1L, "OS-0001", "ABC-123", LocalDateTime.of(2026, 12, 1, 9, 30), "RECIBIDO"))));

        mvc.perform(get("/api/clientes/1/ordenes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigo").value("OS-0001"))
                .andExpect(jsonPath("$.content[0].estado").value("RECIBIDO"));
    }

    @Test
    void ordenesDeClienteInexistenteDevuelve404() throws Exception {
        when(ordenService.listarPorCliente(eq(9L), any(Pageable.class)))
                .thenThrow(ApiException.noEncontrado("No existe"));

        mvc.perform(get("/api/clientes/9/ordenes")).andExpect(status().isNotFound());
    }

    @Test
    void ordenarPorUnCampoQueNoExisteDevuelve400() throws Exception {
        when(clienteService.listar(any(), any(Pageable.class))).thenThrow(
                new PropertyReferenceException("foo", TypeInformation.of(Cliente.class), List.of()));

        mvc.perform(get("/api/clientes?sort=foo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void postValidoDevuelve201() throws Exception {
        when(clienteService.crear(any())).thenReturn(
                new ClienteResponse(1L, "DNI", "12345678", "Ana", null, null, null));

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void postConDniInvalidoDevuelve400ConCuerpoUniforme() throws Exception {
        String dniCorto = """
                {"tipoDocumento":"DNI","numeroDocumento":"1234","nombres":"Ana","telefono":"987654321"}""";

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(dniCorto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detalles[0]").exists());
    }

    @Test
    void conflictoDelServicioDevuelve409() throws Exception {
        when(clienteService.crear(any())).thenThrow(ApiException.conflicto("Documento repetido"));

        mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Documento repetido"))
                .andExpect(jsonPath("$.detalles").doesNotExist());
    }

    @Test
    void deleteDevuelve204() throws Exception {
        mvc.perform(delete("/api/clientes/1")).andExpect(status().isNoContent());
    }

    @Test
    void deleteDeClienteConVehiculosDevuelve409() throws Exception {
        doThrow(ApiException.conflicto("tiene vehículos")).when(clienteService).eliminar(1L);

        mvc.perform(delete("/api/clientes/1")).andExpect(status().isConflict());
    }
}
