package pe.edu.taller.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Year;

public record VehiculoRequest(
        @NotNull Long clienteId,
        @NotBlank @Size(max = 10) String placa,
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
