package pe.edu.taller.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank @Size(max = 10) String tipoDocumento,
        @NotBlank @Size(max = 15) String numeroDocumento,
        @NotBlank @Size(max = 120) String nombres,
        @NotBlank @Size(max = 15) String telefono,
        @Email @Size(max = 120) String correo,
        @Size(max = 200) String direccion
) {

    // Un DNI tiene exactamente 8 dígitos; los demás tipos solo validan la longitud.
    @JsonIgnore
    @AssertTrue(message = "El DNI debe tener 8 dígitos")
    public boolean isDocumentoValido() {
        if (tipoDocumento == null || numeroDocumento == null || !tipoDocumento.trim().equalsIgnoreCase("DNI")) {
            return true;
        }
        return numeroDocumento.trim().matches("\\d{8}");
    }
}
