package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class OrdenEdicionTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void datosValidos() {
        assertThat(validador.validate(new OrdenEdicion("El motor hace ruido", "URGENTE", 3L, LocalDate.now())))
                .isEmpty();
    }

    @Test
    void losEspaciosNoCuentanEnLaFalla() {
        assertThat(validador.validate(new OrdenEdicion("   ruido    ", "URGENTE", 3L, LocalDate.now()))).hasSize(1);
    }

    @Test
    void faltanTodosLosCampos() {
        assertThat(validador.validate(new OrdenEdicion(null, null, null, null))).hasSize(4);
    }
}
