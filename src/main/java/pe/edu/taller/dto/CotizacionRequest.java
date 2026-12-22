package pe.edu.taller.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record CotizacionRequest(@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal monto) {
}
