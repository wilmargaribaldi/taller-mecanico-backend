package pe.edu.taller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// COTIZADO y APROBADO salen de las cotizaciones y CANCELADO de anular: aquí no se piden.
public record EstadoRequest(
        @NotNull @Pattern(regexp = "DIAGNOSTICO|REPARACION|LISTO|ENTREGADO",
                message = "El estado es DIAGNOSTICO, REPARACION, LISTO o ENTREGADO") String estado,
        @Size(max = 200) String comentario
) {

    public EstadoRequest {
        comentario = comentario == null || comentario.isBlank() ? null : comentario.trim();
    }
}
