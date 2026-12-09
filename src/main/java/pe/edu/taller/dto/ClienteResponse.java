package pe.edu.taller.dto;

public record ClienteResponse(
        Long id,
        String tipoDocumento,
        String numeroDocumento,
        String nombres,
        String telefono,
        String correo,
        String direccion
) {
}
