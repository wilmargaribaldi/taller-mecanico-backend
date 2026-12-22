package pe.edu.taller.dto;

import java.time.LocalDateTime;

public record OrdenResumenResponse(
        Long id,
        String codigo,
        String placa,
        LocalDateTime fechaIngreso,
        String estado
) {
}
