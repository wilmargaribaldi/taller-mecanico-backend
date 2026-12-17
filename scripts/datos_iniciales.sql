-- Datos mínimos para poder iniciar sesión. Ejecutar después de crear_tablas.sql.
-- Los nombres de rol se usan tal cual como rol de Spring Security (ROLE_ADMINISTRADOR, ...): no cambiarlos.
USE taller_mecanico;

INSERT INTO rol (nombre) VALUES ('ADMINISTRADOR'), ('RECEPCIONISTA'), ('MECANICO');

-- Administrador SOLO PARA DESARROLLO. Correo: admin@taller.pe  Contraseña: Admin123!
-- Cambiar la contraseña (o borrar este usuario) antes de cualquier despliegue real.
INSERT INTO usuario (rol_id, nombre, correo, password_hash)
SELECT id, 'Administrador', 'admin@taller.pe', '$2a$10$HJlnTbhG0Ea5SPkJ6RiwJOtJtzQVH3qgjaw8G9zYqRYxqQF1iWjCi'
FROM rol WHERE nombre = 'ADMINISTRADOR';
