package pe.edu.taller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrdenListadoResponse(
        Long id,
        String codigo,
        String cliente,
        String placa,
        String mecanico,
        String estado,
        LocalDateTime fechaIngreso,
        BigDecimal total
) {
}
