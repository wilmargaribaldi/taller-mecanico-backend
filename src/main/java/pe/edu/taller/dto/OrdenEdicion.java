package pe.edu.taller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

// Lo único editable de una orden. Que la entrega no sea anterior al ingreso lo valida el servicio.
public record OrdenEdicion(
        @NotBlank @Size(min = 10, max = 500) String fallaReportada,
        @NotNull @Pattern(regexp = "NORMAL|URGENTE", message = "La prioridad es NORMAL o URGENTE") String prioridad,
        @NotNull Long mecanicoId,
        @NotNull LocalDate fechaEntregaEst
) {

    public OrdenEdicion {
        fallaReportada = fallaReportada == null ? null : fallaReportada.trim();
    }
}
