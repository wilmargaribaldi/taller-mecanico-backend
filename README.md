# Sistema para Taller Mecánico — Backend

API REST que reemplaza el cuaderno y las hojas de cálculo de un taller: acompaña cada servicio desde el ingreso del vehículo hasta la entrega.

Proyecto final del curso *Proyecto de Ingeniería de Software* (UNSA, Arequipa). Equipo: Wilmar Garibaldi y Mariafernanda Alemán.

**Stack:** Java 17, Spring Boot 3.3, Spring Security con JWT y BCrypt, Spring Data JPA, MySQL 8, JUnit.

## Estado

Implementados 38 de los 48 endpoints del contrato: autenticación, usuarios, clientes, vehículos, servicios, repuestos, órdenes de servicio y cotizaciones. Faltan pagos, dashboard y reportes (Sprint 3). El frontend en Angular va en un repositorio aparte.

## Requisitos

- JDK 17
- Maven 3.9 o superior
- MySQL 8 en `localhost:3306`

## Ejecución

**1. Crear la base de datos** (desde la raíz del repositorio):

```powershell
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < scripts\crear_tablas.sql"
```

```powershell
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < scripts\datos_iniciales.sql"
```

> `crear_tablas.sql` **borra las tablas** antes de crearlas: no ejecutarlo sobre una base con datos que se quieran conservar.

**2. Levantar la API** en `http://localhost:8080`:

```powershell
mvn spring-boot:run
```

**3. Probar.** `datos_iniciales.sql` crea un usuario por rol, solo para desarrollo (las credenciales están comentadas en el script). [docs/Prueba_endpoints.txt](docs/Prueba_endpoints.txt) tiene cada endpoint con su cuerpo, reglas y errores.

## Configuración

Los valores por defecto sirven solo para desarrollo local; se reemplazan con variables de entorno.

| Variable | Por defecto | Para qué |
|---|---|---|
| `DB_USER` | `root` | Usuario de MySQL |
| `DB_PASSWORD` | `root` | Contraseña de MySQL |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/taller_mecanico` | Servidor y base de datos |
| `JWT_SECRET` | clave de desarrollo | Firma del token (mínimo 32 caracteres). **Cambiarla fuera de desarrollo** |
| `JWT_MINUTOS` | `30` | Duración del token desde el inicio de sesión |

CORS solo permite `http://localhost:4200` (el frontend en desarrollo).

## Pruebas

No necesitan MySQL:

```powershell
mvn test
```

## Roles y flujo de la orden

- **Administrador:** todos los módulos; usuarios, precios, repuestos y anulación de órdenes.
- **Recepcionista:** clientes, vehículos, órdenes y cotizaciones.
- **Mecánico:** solo las órdenes que tiene asignadas.

`RECIBIDO → DIAGNOSTICO → COTIZADO → APROBADO → REPARACION → LISTO → ENTREGADO`, o `CANCELADO` si se anula. No se saltan etapas y cada cambio queda en el historial.

## Estructura

```
src/main/java/pe/edu/taller/
  config/       seguridad, JWT, CORS y paginación
  controller/   endpoints
  service/      reglas de negocio
  repository/   acceso a datos
  entity/       entidades JPA
  dto/          entradas (con validación) y salidas
  exception/    errores uniformes
scripts/        creación de la base y datos iniciales
docs/           requerimientos, historias, diagrama y plan
```
