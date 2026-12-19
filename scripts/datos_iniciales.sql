-- Datos mínimos para poder iniciar sesión. Ejecutar después de crear_tablas.sql.
-- Los nombres de rol se usan tal cual como rol de Spring Security (ROLE_ADMINISTRADOR, ...): no cambiarlos.
USE taller_mecanico;

INSERT INTO rol (nombre) VALUES ('ADMINISTRADOR'), ('RECEPCIONISTA'), ('MECANICO');

-- Un usuario por rol, SOLO PARA DESARROLLO (para probar los permisos de cada rol).
--   admin@taller.pe       Admin123!      ADMINISTRADOR
--   recepcion@taller.pe   Recep123!      RECEPCIONISTA
--   mecanico@taller.pe    Mecanico123!   MECANICO
-- Cambiar las contraseñas (o borrar estos usuarios) antes de cualquier despliegue real.
INSERT INTO usuario (rol_id, nombre, correo, password_hash)
SELECT id, 'Administrador', 'admin@taller.pe', '$2a$10$HJlnTbhG0Ea5SPkJ6RiwJOtJtzQVH3qgjaw8G9zYqRYxqQF1iWjCi'
FROM rol WHERE nombre = 'ADMINISTRADOR';

INSERT INTO usuario (rol_id, nombre, correo, password_hash)
SELECT id, 'Recepcionista', 'recepcion@taller.pe', '$2a$10$PGhtjwWkk4jl9r7JVsNGluN1PHMuJpAeuRMJ0QS68wZMPqAvR2AWq'
FROM rol WHERE nombre = 'RECEPCIONISTA';

INSERT INTO usuario (rol_id, nombre, correo, password_hash)
SELECT id, 'Mecánico', 'mecanico@taller.pe', '$2a$10$eixC33Z9jx1ka4ZUjchTX.Pwd9U9I89qEcRqgnLhAc.XTPngwr4Yy'
FROM rol WHERE nombre = 'MECANICO';
