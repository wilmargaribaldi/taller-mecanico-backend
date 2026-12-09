package pe.edu.taller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank @Size(max = 10) String tipoDocumento,
        @NotBlank @Size(max = 15) String numeroDocumento,
        @NotBlank @Size(max = 120) String nombres,
        @Size(max = 15) String telefono,
        @Email @Size(max = 120) String correo,
        @Size(max = 200) String direccion
) {
}
