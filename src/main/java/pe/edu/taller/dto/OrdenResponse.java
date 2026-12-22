package pe.edu.taller.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Orden completa. Lleva cliente y vehículo porque el Mecánico no puede consultar esas APIs.
public record OrdenResponse(
        Long id,
        String codigo,
        String estado,
        String prioridad,
        LocalDateTime fechaIngreso,
        LocalDate fechaEntregaEst,
        LocalDateTime fechaEntrega,
        Integer kilometraje,
        String fallaReportada,
        String diagnostico,
        String trabajosRealizados,
        ClienteResponse cliente,
        VehiculoResponse vehiculo,
        MecanicoResponse mecanico,
        List<Servicio> servicios,
        List<Repuesto> repuestos,
        BigDecimal total,
        BigDecimal pagado,
        BigDecimal saldo
) {

    public record Servicio(Long id, Integer servicioId, String nombre, Integer cantidad, BigDecimal precio) {
    }

    public record Repuesto(Long id, Long repuestoId, String codigo, String nombre, Integer cantidad,
            BigDecimal precioUnitario) {
    }
}
