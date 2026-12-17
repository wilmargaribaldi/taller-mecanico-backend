package pe.edu.taller.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Year;

public record VehiculoRequest(
        @NotNull Long clienteId,
        // Auto ABC-123 o moto 1234-AB: 2 a 4 letras/dígitos, guion opcional, 2 a 4 más.
        @NotBlank @Size(max = 10) @Pattern(regexp = "\\s*[A-Za-z0-9]{2,4}-?[A-Za-z0-9]{2,4}\\s*",
                message = "La placa no tiene un formato válido") String placa,
        @NotBlank @Size(max = 40) String marca,
        @NotBlank @Size(max = 40) String modelo,
        @Min(1900) Integer anio,
        @Size(max = 30) String color,
        @Size(max = 20) String combustible
) {

    @JsonIgnore
    @AssertTrue(message = "El año no puede ser futuro")
    public boolean isAnioValido() {
        return anio == null || anio <= Year.now().getValue();
    }
}
