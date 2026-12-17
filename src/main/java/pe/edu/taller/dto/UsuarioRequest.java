package pe.edu.taller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Crear. Editar usa UsuarioEdicion: la contraseña no se cambia desde ahí.
public record UsuarioRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Email @Size(max = 120) String correo,
        // 72 es el máximo que BCrypt lee.
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Integer rolId
) {
}
