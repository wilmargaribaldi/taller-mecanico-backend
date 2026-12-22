package pe.edu.taller.dto;

import java.time.LocalDateTime;

public record HistorialResponse(LocalDateTime fecha, String estado, String usuario, String comentario) {
}
