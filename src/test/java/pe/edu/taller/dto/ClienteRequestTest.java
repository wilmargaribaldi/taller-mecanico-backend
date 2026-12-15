package pe.edu.taller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClienteRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean esValido(String tipo, String documento, String nombres, String correo) {
        return validator.validate(new ClienteRequest(tipo, documento, nombres, "987654321", correo, null)).isEmpty();
    }

    @Test
    void dniDeOchoDigitosEsValido() {
        assertThat(esValido("DNI", "12345678", "Ana", "ana@mail.com")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1234567", "123456789", "1234567a", "12 45678"})
    void dniQueNoTieneOchoDigitosEsInvalido(String documento) {
        assertThat(esValido("DNI", documento, "Ana", null)).isFalse();
    }

    @Test
    void otrosTiposDeDocumentoNoExigenOchoDigitos() {
        assertThat(esValido("CE", "A123456", "Ana", null)).isTrue();
    }

    @Test
    void correoMalFormadoEsInvalido() {
        assertThat(esValido("DNI", "12345678", "Ana", "sin-arroba")).isFalse();
    }

    @Test
    void sinNombresODocumentoEsInvalido() {
        assertThat(esValido("DNI", "12345678", " ", null)).isFalse();
        assertThat(esValido("DNI", null, "Ana", null)).isFalse();
    }

    @Test
    void sinTelefonoEsInvalido() {
        for (String telefono : new String[] {null, "", "  "}) {
            ClienteRequest r = new ClienteRequest("DNI", "12345678", "Ana", telefono, null, null);
            assertThat(validator.validate(r)).hasSize(1);
        }
    }
}
