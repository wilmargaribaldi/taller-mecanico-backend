package pe.edu.taller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// El motivo queda en el historial de la orden.
public record AnulacionRequest(@NotBlank @Size(max = 200) String comentario) {

    public AnulacionRequest {
        comentario = comentario == null ? null : comentario.trim();
    }
}
