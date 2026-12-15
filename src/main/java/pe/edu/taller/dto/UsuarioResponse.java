package pe.edu.taller.dto;

// Nunca incluye la contraseña ni su hash.
public record UsuarioResponse(Long id, String nombre, String correo, String rol, Boolean activo) {
}
