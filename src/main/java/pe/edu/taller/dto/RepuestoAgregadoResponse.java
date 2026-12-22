package pe.edu.taller.dto;

import java.math.BigDecimal;

// La línea agregada y cómo queda el total de la orden.
public record RepuestoAgregadoResponse(OrdenResponse.Repuesto detalle, BigDecimal total) {
}
