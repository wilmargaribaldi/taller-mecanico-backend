package pe.edu.taller.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

// Sin fecha de ingreso ni precios: los pone el servidor.
public record OrdenRequest(
        @NotNull Long vehiculoId,
        @NotNull Long mecanicoId,
        @NotNull @PositiveOrZero Integer kilometraje,
        @NotBlank @Size(min = 10, max = 500) String fallaReportada,
        @NotNull @Pattern(regexp = "NORMAL|URGENTE", message = "La prioridad es NORMAL o URGENTE") String prioridad,
        // La orden ingresa hoy, así que "no anterior al ingreso" es hoy o después.
        @NotNull @FutureOrPresent(message = "La entrega estimada no puede ser anterior al ingreso") LocalDate fechaEntregaEst,
        @NotEmpty(message = "Se necesita al menos un servicio") List<@NotNull @Valid Servicio> servicios,
        List<@NotNull @Valid Repuesto> repuestos
) {

    // Se recorta antes de validar, para que los espacios no cuenten en la longitud.
    public OrdenRequest {
        fallaReportada = fallaReportada == null ? null : fallaReportada.trim();
    }

    // cantidad es opcional: sin ella vale 1.
    public record Servicio(@NotNull Integer servicioId, @Positive @Max(100) Integer cantidad) {
    }

    public record Repuesto(@NotNull Long repuestoId, @NotNull @Positive Integer cantidad) {
    }
}
