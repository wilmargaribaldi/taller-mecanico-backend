package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ServicioRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean esValido(String nombre, String precio) {
        BigDecimal p = precio == null ? null : new BigDecimal(precio);
        return validator.validate(new ServicioRequest(nombre, null, p)).isEmpty();
    }

    @Test
    void servicioConNombreYPrecioPositivoEsValido() {
        assertThat(esValido("Cambio de aceite", "80.00")).isTrue();
    }

    @Test
    void nombreVacioOMuyLargoEsInvalido() {
        assertThat(esValido(" ", "80")).isFalse();
        assertThat(esValido("x".repeat(101), "80")).isFalse();
    }

    @Test
    void precioCeroNegativoOFaltanteEsInvalido() {
        assertThat(esValido("Aceite", "0")).isFalse();
        assertThat(esValido("Aceite", "-5")).isFalse();
        assertThat(esValido("Aceite", null)).isFalse();
    }

    @Test
    void precioConMasDeDosDecimalesEsInvalido() {
        assertThat(esValido("Aceite", "10.123")).isFalse();
    }
}
