package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Year;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VehiculoRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean esValido(String placa, Integer anio) {
        return validator.validate(new VehiculoRequest(1L, placa, "Toyota", "Yaris", anio, null, null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC-123", "abc123", "1234-AB", "AB-1234"})
    void aceptaPlacasDeAutoYMoto(String placa) {
        assertThat(esValido(placa, 2020)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {" ", "ABCDEFGHIJK", "!!!", "ABC_123", "ABC 123", "A-B-C-1", "AB"})
    void placaVaciaMuyLargaOSinFormatoEsInvalida(String placa) {
        assertThat(esValido(placa, 2020)).isFalse();
    }

    @Test
    void anioActualOSinAnioEsValido() {
        assertThat(esValido("ABC-123", Year.now().getValue())).isTrue();
        assertThat(esValido("ABC-123", null)).isTrue();
    }

    @Test
    void anioFuturoEsInvalido() {
        assertThat(esValido("ABC-123", Year.now().getValue() + 1)).isFalse();
    }

    @Test
    void sinClienteEsInvalido() {
        assertThat(validator.validate(new VehiculoRequest(null, "ABC-123", "Toyota", "Yaris", 2020, null, null)))
                .isNotEmpty();
    }
}
