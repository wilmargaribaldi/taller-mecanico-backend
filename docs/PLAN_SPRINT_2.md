# Plan del Sprint 2: órdenes, cotizaciones y Angular

> **Se implementa por partes, NO en una sola sesión.** Todo junto no cabe en el contexto. Cada parte es una sesión nueva. Dentro de ella, **cada cosa a implementar lleva su propia rama y su Pull Request** a `develop`, revisado por el otro integrante (ver "Ramas"). No se empieza una parte sin terminar las que necesita.
>
> Para arrancar cada sesión: *"Lee docs/PLAN_SPRINT_2.md e implementa la Parte X"*. Al cerrar, marcar la casilla en este archivo.

## Contexto
El backend del Sprint 1 está fusionado (25 de 48 endpoints, pruebas en verde). Faltan 13 endpoints (órdenes y cotizaciones) y todo el frontend. Historias: HU-07 a HU-12 (33 puntos) y el criterio 3 de HU-04.

## Avance
| Parte | Contenido | Necesita | Hecha |
|---|---|---|---|
| 0 | Preparación | — | [ ] |
| B1 | Crear, listar y ver órdenes | 0 | [x] |
| B2 | Editar, estado, diagnóstico, historial | B1 | [x] |
| B3 | Repuestos de la orden y anular | B2 | [x] |
| B4 | Cotizaciones | B2 | [x] |
| F1 | Angular: base, login y menú | 0 | [x] |
| F2 | Angular: clientes y vehículos | F1 | [x] |
| F3 | Angular: repuestos, servicios, usuarios | F1 | [ ] |
| F4 | Angular: listado y formulario de orden | F1, B1 | [ ] |
| F5 | Angular: seguimiento de la orden | F4, B2, B3, B4 | [ ] |

Las partes B (backend) y F (frontend) pueden avanzar en paralelo, una persona en cada lado. Ambos revisan y deben poder explicar todo.

## Ramas
Mismo formato que en el Sprint 1 (`feature/hu-NN-nombre`). Dentro de cada parte se trabajan en el orden de la tabla.

| Parte | Rama | Qué incluye |
|---|---|---|
| 0 | `develop` (directo, sin rama `feature` ni PR) | `docs/PLAN_SPRINT_2.md` |
| B1 | `feature/hu-07-ordenes` | Entidades base y `POST /api/ordenes` |
| B1 | `feature/hu-12-mis-ordenes` | Listar y ver órdenes; el Mecánico solo las suyas |
| B2 | `feature/hu-11-estados` | `PATCH .../estado` y `GET .../historial` |
| B2 | `feature/hu-10-diagnostico` | `PATCH .../diagnostico` |
| B2 | `feature/hu-07-editar-orden` | `PUT /api/ordenes/{id}` |
| B3 | `feature/hu-10-repuestos-orden` | Agregar y quitar repuestos |
| B3 | `feature/hu-11-anular-orden` | `PATCH .../anular` |
| B4 | `feature/hu-08-cotizaciones` | Listar y crear cotizaciones |
| B4 | `feature/hu-09-aprobacion` | Aprobar o rechazar |
| F1 | `feature/hu-01-login` | Base Angular, login y menú |
| F2 | `feature/hu-03-clientes`, `feature/hu-04-vehiculos` | Una pantalla por rama |
| F3 | `feature/hu-13-repuestos`, `feature/hu-21-servicios`, `feature/hu-02-usuarios` | Una pantalla por rama |
| F4 | `feature/hu-07-ordenes`, `feature/hu-12-mis-ordenes` | Formulario; listados |
| F5 | `feature/hu-11-estados`, `feature/hu-10-diagnostico`, `feature/hu-08-cotizaciones` | Seguimiento y anular; diagnóstico y repuestos; cotización y aprobación |

Las ramas F van en `taller-frontend`, que necesita sus propias `main` y `develop` antes de F1.

**Pasos de cada rama** (la Parte 0 no los usa)
1. Actualizar `develop` (`git switch develop`, `git pull`) y crear la rama desde ahí. Si la rama anterior de la que depende aún no está fusionada, crearla desde esa y fusionar en orden.
2. Commits pequeños con prefijo (`feat:`, `fix:`, `test:`, `docs:`).
3. Con las pruebas en verde, subir la rama y abrir el PR a `develop`. Fusiona quien revisa, no quien lo escribió.
4. Al cerrar el sprint, PR de `develop` a `main`.

## Decisiones acordadas
Los documentos no las resuelven; quedan así para todas las partes.

1. **Sobrecosto:** si `total > monto aprobado × 1.10`, no se puede pasar a `LISTO` (409). Una nueva cotización devuelve la orden a `COTIZADO`.
2. **Cotización rechazada:** la orden sigue en `COTIZADO` y admite otra. Si ya había una aprobada (nueva cotización por sobrecosto), vuelve a `APROBADO` con la aprobada vigente; `LISTO` sigue bloqueado mientras se supere el 10 %.
3. **Quién cambia el estado** con `PATCH /estado`:
   - Mecánico (solo sus órdenes): `DIAGNOSTICO`, `REPARACION`, `LISTO`.
   - Recepcionista: `ENTREGADO`.
   - Administrador: los cuatro.
   - `COTIZADO` y `APROBADO` solo salen de cotizaciones; `CANCELADO` solo de anular.
4. **Aprobación:** `PATCH /api/cotizaciones/{id}` recibe `estado` y `medio` (`PRESENCIAL`, `TELEFONO`, `WHATSAPP`, `CORREO`). Se guardan usuario y fecha.
5. **Cotizar exige diagnóstico** (HU-08).
6. **Entrega:** sin pagos hasta el Sprint 3, el saldo es el total; en la práctica solo el Administrador entrega.

## Reglas para todas las partes
- Responder y comentar en español; nombres sin tildes. Usar el skill `ponytail`.
- Seguir las capas actuales (`controller`, `service`, `repository`, `dto` con records, `entity`).
- Errores con `ApiException`. Falta `ApiException.prohibido` (403): agregarlo en B1. No lanzar `AccessDeniedException` desde un servicio: `GlobalExceptionHandler` la convertiría en 500.
- Toda operación que modifique una orden la carga con bloqueo (`@Lock(PESSIMISTIC_WRITE)`), para que dos peticiones simultáneas no devuelvan stock dos veces ni creen dos cotizaciones pendientes.
- Cada endpoint nuevo se agrega a `PermisosPorEndpointTest.ENDPOINTS` y a `docs/Prueba_endpoints.txt`.
- Las páginas ya salen como `{ content, page }` (`PaginacionConfig`): no hay que cambiar nada.
- Leer en `instrucciones/Endpoints_API_Taller.docx` la fila de cada endpoint antes de implementarlo.

## Parte 0: preparación
- Al aprobar el plan: guardarlo como `docs/PLAN_SPRINT_2.md`, hacer commit directo en `develop` y subirlo a `origin`.
- Usuario: en Jira, pasar HU-07 a HU-12 al Sprint 2 con responsable y verificar el acceso del docente.
- Crear el repositorio `taller-frontend` y clonarlo junto a este.
- Actualizar en `CLAUDE.local.md` la sección "Estado actual" (dice que no hay código).

## Parte B1: base de órdenes (HU-07, HU-12)
**Endpoints:** `POST /api/ordenes`, `GET /api/ordenes`, `GET /api/ordenes/{id}`.

**Archivos**
- Entidades nuevas: `HistorialEstado`, `DetalleServicio`, `DetalleRepuesto`, `Pago` (solo lectura, para `pagado` y `saldo`).
- `OrdenServicio`: setters; cambiar `mecanicoId` por `@ManyToOne Usuario mecanico`.
- `OrdenService`, `OrdenServicioRepository`, nuevo `OrdenController`, DTOs.
- `RepuestoRepository`: `UPDATE ... SET stock = stock - :cantidad WHERE id = :id AND activo AND stock >= :cantidad`; 0 filas = 409.
- `SecurityConfig`: `POST /api/ordenes` para Administrador y Recepcionista; los `GET` para los tres roles.
- `OrdenResumenResponse`: agregar `id` (hoy Angular no podría abrir la orden desde el historial del cliente).

**Reglas**
- Todo en una transacción; estado `RECIBIDO` y primer registro en el historial.
- Falla de 10 a 500; prioridad `NORMAL` o `URGENTE`; mínimo 1 servicio; servicios y repuestos activos.
- Mecánico activo y con rol `MECANICO`.
- Kilometraje no menor al mayor de las órdenes no anuladas del vehículo.
- Fecha de ingreso la pone el servidor; entrega estimada obligatoria y no anterior.
- Precios copiados del catálogo al detalle; el cliente no los envía.
- Código `OS-000001` a partir del id (la columna es obligatoria y única: guardar con un valor temporal y actualizar).
- Listado: filtros `buscar` (código, placa o cliente), `estado`, `mecanicoId`, `desde`, `hasta` (`desde <= hasta`); más recientes primero; `@EntityGraph` para evitar N+1.
- El Mecánico solo ve las suyas: el listado ignora su `mecanicoId`; ver una ajena da 403.
- El detalle incluye datos de cliente y vehículo, porque el Mecánico no puede llamar a esas APIs.

## Parte B2: ciclo de la orden (HU-10, HU-11)
**Endpoints:** `PUT /api/ordenes/{id}`, `PATCH .../estado`, `PATCH .../diagnostico`, `GET .../historial`.

- Entidad nueva `Cotizacion` y su repositorio (para saber el monto aprobado).
- Flujo sin saltos: `RECIBIDO → DIAGNOSTICO → COTIZADO → APROBADO → REPARACION → LISTO → ENTREGADO`.
- `REPARACION` exige cotización aprobada; `LISTO` aplica la decisión 1; `ENTREGADO` exige `LISTO` y saldo 0 salvo Administrador, y llena `fecha_entrega`.
- Permisos según la decisión 3. Cada cambio va al historial.
- Editar: Administrador y Recepcionista; validar el mecánico solo si cambia.
- Diagnóstico: mecánico asignado o Administrador; actualiza solo los campos enviados (al menos uno).
- Orden `ENTREGADO` o `CANCELADO`: nada se edita (409).
- Pruebas unitarias de cada transición válida e inválida (es la regla que más se evalúa).

## Parte B3: repuestos y anulación
**Endpoints:** `POST .../repuestos`, `DELETE .../repuestos/{detalleId}`, `PATCH .../anular`.

- Agregar y quitar: los tres roles (Mecánico solo en las suyas). Descontar o devolver stock y recalcular `total` en la misma transacción.
- No agregar en `LISTO` (saltaría el control del 10 %), `ENTREGADO` ni `CANCELADO`. No quitar en `ENTREGADO` ni `CANCELADO`.
- El `detalleId` debe pertenecer a esa orden (404).
- Anular: solo Administrador, con comentario; devuelve todo el stock; no si está `ENTREGADO` ni ya `CANCELADO` (409). Los detalles se conservan.
- Pruebas: stock insuficiente, devolución al quitar y al anular, doble anulación.

## Parte B4: cotizaciones (HU-08, HU-09)
**Endpoints:** `GET` y `POST /api/ordenes/{id}/cotizaciones`, `PATCH /api/cotizaciones/{id}`. Solo Administrador y Recepcionista.

- Estados `PENDIENTE`, `APROBADA`, `RECHAZADA`; monto > 0; una sola pendiente (409).
- Se puede cotizar: en `DIAGNOSTICO` con diagnóstico; en `COTIZADO` tras un rechazo; en `APROBADO` o `REPARACION` solo si hay sobrecosto (decisión 1).
- Crear deja la orden en `COTIZADO`; aprobar la deja en `APROBADO`. Ambos van al historial.
- Responder solo si está `PENDIENTE` (409) y la orden no está anulada.
- Probar el flujo completo, incluido el sobrecosto.

## Frontend (`taller-frontend`)
Antes de cada parte, revisar la pantalla en Figma (`docs/Figma.txt`). Cada formulario valida igual que el backend y muestra `mensaje` y `detalles` del error. Debe verse bien en computadora y tableta. CORS ya permite `http://localhost:4200`.

- **F1:** proyecto Angular, servicio de sesión, interceptor (token y 401), guards por rol, layout con menú según rol, login (mostrar u ocultar contraseña, botón deshabilitado, "sesión expirada"). El enlace de recuperar contraseña no tiene endpoint: preguntar al equipo cómo tratarlo.
- **F2:** clientes y vehículos con búsqueda y paginación. La ficha del cliente muestra vehículos e historial. El historial del vehículo (HU-04) usa `GET /api/ordenes?buscar=placa`, así que se completa cuando exista B1.
- **F3:** repuestos (resaltar `stock <= stockMinimo`, como pide HU-13; el filtro `stockBajo` de la API usa `<`, como pide el cuadernillo), servicios y usuarios. Al editar un repuesto, recargarlo al abrir el formulario.
- **F4:** listado con filtros y colores por estado, "Mis órdenes" (mensaje si está vacía) y formulario de orden según la tabla de la Pantalla 3 de los Lineamientos.
- **F5:** línea de estados, diagnóstico y trabajos, repuestos, historial, cotización con aprobación y anular. Los pagos quedan para el Sprint 3.

## Verificación de cada parte
- Backend: `mvn test`; luego `mvn spring-boot:run` contra MySQL local (`scripts/crear_tablas.sql` y `datos_iniciales.sql`, solo en una BD sin datos que conservar) y probar los endpoints nuevos con cada rol. Las pruebas actuales usan mocks: **las consultas y el descuento de stock solo se comprueban contra MySQL**.
- Frontend: `ng build`, y recorrer la pantalla en el navegador con el backend levantado y cada rol.
- Cierre del sprint: flujo completo desde crear la orden hasta entregarla, con los tres roles.

## Limitaciones conocidas y lo que queda fuera
- El token vence 30 minutos después del login, no por inactividad como pide RNF-02. Renovarlo requiere un endpoint que no está entre los 48; decidirlo antes de la entrega final.
- Editar un repuesto reemplaza el stock: un formulario abierto hace rato puede borrar descuentos hechos por órdenes.
- La fecha de ingreso y la validación de la entrega estimada usan la zona horaria del servidor: en Docker definir `TZ=America/Lima` (en UTC, desde las 19:00 se rechazaría una entrega para el mismo día).
- No hay endpoint para agregar servicios a una orden ya creada; los costos extra solo entran como repuestos.
- Para el Sprint 3: pagos, dashboard, reportes, Docker, SonarQube y manual de usuario.
