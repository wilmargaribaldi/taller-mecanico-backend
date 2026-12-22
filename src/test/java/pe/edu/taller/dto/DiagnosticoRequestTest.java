package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class DiagnosticoRequestTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void bastaUnoDeLosDosCampos() {
        assertThat(validador.validate(new DiagnosticoRequest("Falla en la bujía", "  "))).isEmpty();
        assertThat(validador.validate(new DiagnosticoRequest(null, "Cambio de bujías"))).isEmpty();
    }

    @Test
    void sinNingunoEsInvalido() {
        assertThat(validador.validate(new DiagnosticoRequest(" ", null))).hasSize(1);
    }

    @Test
    void masDe500CaracteresEsInvalido() {
        assertThat(validador.validate(new DiagnosticoRequest("x".repeat(501), null))).hasSize(1);
    }
}
