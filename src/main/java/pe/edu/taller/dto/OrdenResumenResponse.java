package pe.edu.taller.dto;

import java.time.LocalDateTime;

public record OrdenResumenResponse(
        String codigo,
        String placa,
        LocalDateTime fechaIngreso,
        String estado
) {
}
