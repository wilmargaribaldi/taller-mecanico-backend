package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrdenRequestTest {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();
    private static final List<OrdenRequest.Servicio> UN_SERVICIO = List.of(new OrdenRequest.Servicio(1, 1));

    private static List<String> camposInvalidos(String falla, String prioridad, LocalDate entrega,
            List<OrdenRequest.Servicio> servicios, List<OrdenRequest.Repuesto> repuestos) {
        OrdenRequest request = new OrdenRequest(1L, 3L, 1000, falla, prioridad, entrega, servicios, repuestos);
        return VALIDADOR.validate(request).stream().map(v -> v.getPropertyPath().toString()).toList();
    }

    @Test
    void peticionValidaSinRepuestos() {
        assertThat(camposInvalidos("Ruido raro", "URGENTE", LocalDate.now(), UN_SERVICIO, null)).isEmpty();
    }

    @Test
    void fallaCortaAunqueLaRellenenEspacios() {
        assertThat(camposInvalidos("   ruido        ", "NORMAL", LocalDate.now(), UN_SERVICIO, null))
                .containsExactly("fallaReportada");
    }

    @Test
    void fallaDeMasDe500() {
        assertThat(camposInvalidos("a".repeat(501), "NORMAL", LocalDate.now(), UN_SERVICIO, null))
                .containsExactly("fallaReportada");
    }

    @Test
    void prioridadDesconocidaEntregaPasadaYSinServicios() {
        assertThat(camposInvalidos("Ruido raro", "ALTA", LocalDate.now().minusDays(1), List.of(), null))
                .containsExactlyInAnyOrder("prioridad", "fechaEntregaEst", "servicios");
    }

    @Test
    void cantidadDeRepuestoDebeSerPositiva() {
        assertThat(camposInvalidos("Ruido raro", "NORMAL", LocalDate.now(), UN_SERVICIO,
                List.of(new OrdenRequest.Repuesto(1L, 0))))
                .containsExactly("repuestos[0].cantidad");
    }
}
