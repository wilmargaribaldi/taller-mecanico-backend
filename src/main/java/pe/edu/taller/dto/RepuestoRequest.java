package pe.edu.taller.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RepuestoRequest(
        @NotBlank @Size(max = 20) String codigo,
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 50) String categoria,
        @NotNull @PositiveOrZero Integer stock,
        @NotNull @PositiveOrZero Integer stockMinimo,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal precioVenta
) {
}
