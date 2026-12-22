package pe.edu.taller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// usuario es quien registró la respuesta del cliente; como medio y fechaRespuesta, es null mientras está PENDIENTE.
public record CotizacionResponse(Long id, Long ordenId, BigDecimal monto, String estado, LocalDateTime fechaEmision,
        LocalDateTime fechaRespuesta, String medio, String usuario) {
}
