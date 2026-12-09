package pe.edu.taller.dto;

public record VehiculoResponse(
        Long id,
        Long clienteId,
        String clienteNombres,
        String placa,
        String marca,
        String modelo,
        Integer anio,
        String color,
        String combustible
) {
}
