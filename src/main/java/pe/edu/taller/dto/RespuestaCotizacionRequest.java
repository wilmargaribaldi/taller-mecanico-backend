package pe.edu.taller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// Lo que contestó el cliente y por qué medio.
public record RespuestaCotizacionRequest(
        @NotNull @Pattern(regexp = "APROBADA|RECHAZADA", message = "El estado es APROBADA o RECHAZADA") String estado,
        @NotNull @Pattern(regexp = "PRESENCIAL|TELEFONO|WHATSAPP|CORREO",
                message = "El medio es PRESENCIAL, TELEFONO, WHATSAPP o CORREO") String medio
) {
}
