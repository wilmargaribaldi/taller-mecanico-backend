package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RepuestoRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean esValido(Integer stock, Integer minimo, String precio) {
        BigDecimal p = precio == null ? null : new BigDecimal(precio);
        return validator.validate(new RepuestoRequest("FLT-01", "Filtro", null, stock, minimo, p)).isEmpty();
    }

    @Test
    void stockYMinimoEnCeroSonValidos() {
        assertThat(esValido(0, 0, "10.00")).isTrue();
    }

    @Test
    void stockOMinimoNegativoEsInvalido() {
        assertThat(esValido(-1, 0, "10.00")).isFalse();
        assertThat(esValido(5, -1, "10.00")).isFalse();
    }

    @Test
    void precioCeroNegativoOFaltanteEsInvalido() {
        assertThat(esValido(5, 1, "0")).isFalse();
        assertThat(esValido(5, 1, "-3")).isFalse();
        assertThat(esValido(5, 1, null)).isFalse();
    }

    @Test
    void precioConMasDeDosDecimalesEsInvalido() {
        assertThat(esValido(5, 1, "10.123")).isFalse();
    }
}
