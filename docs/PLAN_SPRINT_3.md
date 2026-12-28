# Plan del Sprint 3: pagos, dashboard, reportes y entrega final

> Mismas reglas que en el Sprint 2 (`PLAN_SPRINT_2.md`): una parte a la vez, cada funcionalidad en su rama con Pull Request a `develop` revisado por el otro integrante. Al cerrar cada parte, marcar la casilla.

## Contexto
El Sprint 2 está fusionado (38 de 48 endpoints y las pantallas hasta el seguimiento de la orden). Faltan 10 endpoints (2 de pagos, 4 de dashboard, 4 de reportes) y la entrega final. Historias: HU-16, HU-18 y HU-19.

## Avance
| Parte | Contenido | Necesita | Hecha |
|---|---|---|---|
| 0 | Cierre del Sprint 2 | — | [ ] |
| B1 | Pagos (backend) | 0 | [ ] |
| F1 | Pagos y comprobante (Angular) | B1 | [ ] |
| B2 | Dashboard (backend) | B1 | [ ] |
| F2 | Dashboard (Angular) | B2 | [ ] |
| B3 | Reportes y exportación (backend) | B1 | [ ] |
| F3 | Reportes (Angular) | B3 | [ ] |
| C | Entrega final | todas | [ ] |

## Ramas
| Parte | Rama | Repositorio |
|---|---|---|
| 0 | `fix/hu-02-rol-propio` | backend |
| B1, F1 | `feature/hu-16-pagos` | backend y frontend |
| B2, F2 | `feature/hu-18-dashboard` | backend y frontend |
| B3, F3 | `feature/hu-19-reportes` | backend y frontend |

## Decisiones acordadas
1. **Ingreso:** total de las órdenes `ENTREGADO`, por fecha de entrega; **cobrado** es lo pagado de esas mismas órdenes. Vale para el dashboard y para los reportes. Los adelantos de órdenes sin entregar se ven solo en deudas.
2. **Tiempo promedio del mecánico:** desde el ingreso hasta `LISTO` (no cuenta la espera del recojo).
3. **Comprobante:** se imprime o se guarda como PDF desde el navegador; no hay endpoint nuevo.
4. **Exportación:** `xlsx` (Apache POI) y `pdf` (OpenPDF), como pide el cuadernillo.
5. **Anular una orden con pagos:** se permite, con un aviso en pantalla. Los pagos quedan registrados, pero la orden anulada no entra en dashboard ni reportes.
6. **Bitácora (HU-20):** no se construye. El historial de la orden guarda quién anuló y quién autorizó una entrega con saldo (comentario automático).

## Reglas para todas las partes
Las del Sprint 2. Además: cada endpoint nuevo se agrega a `PermisosPorEndpointTest.ENDPOINTS` y a `docs/Prueba_endpoints.txt`.

## Parte 0: cierre del Sprint 2
- El Administrador no puede cambiar su propio rol (el sistema podría quedar sin administrador).
- Probar el flujo completo, de crear la orden a entregarla, en una BD limpia.
- Marcar F5 en `PLAN_SPRINT_2.md`.

## Parte B1: pagos (HU-16)
**Endpoints:** `GET` y `POST /api/ordenes/{id}/pagos`. Solo Administrador y Recepcionista.

- Monto mayor a 0, con máximo 2 decimales, y no mayor al saldo (409). No en órdenes anuladas (409); sí en órdenes entregadas, para cobrar una deuda.
- Medio de pago: `EFECTIVO`, `TARJETA`, `TRANSFERENCIA`, `YAPE` o `PLIN`. Referencia opcional (máximo 50).
- El pago carga la orden con bloqueo: dos cobros simultáneos no superan el saldo.
- No se quita un repuesto si el total quedara por debajo de lo ya pagado (409).
- Entregar con saldo (solo Administrador) deja en el historial `Entrega autorizada con saldo S/ ...`.

## Parte F1: pagos en Angular
- En el seguimiento de la orden: lista de pagos y formulario "Registrar pago" (monto, medio, referencia).
- "Generar PDF": comprobante con cliente, vehículo, servicios, repuestos, total, pagado y saldo, impreso desde el navegador. Solo se agregan estilos `@media print`; la pantalla no cambia.
- Al anular una orden con pagos, el aviso lo indica.

## Parte B2: dashboard (HU-18)
**Endpoints:** `GET /api/dashboard/resumen`, `ingresos-por-mes`, `ordenes-por-estado` y `servicios-top`. Administrador y Recepcionista.

- `desde <= hasta` (400); `limite` entre 1 y 20. Sin datos devuelve ceros, no un error.
- "En proceso": órdenes que no están `ENTREGADO` ni `CANCELADO`. "Stock bajo": `stock <= stockMinimo` (HU-13).

## Parte F2: dashboard en Angular
- Reemplazar los datos de ejemplo; el filtro de fechas actualiza todo.
- "Órdenes por mecánico" lo piden los Lineamientos y ningún endpoint de dashboard lo da: usar el reporte de productividad y mostrarlo solo al Administrador (se completa cuando exista B3).

## Parte B3: reportes (HU-19)
**Endpoints:** `GET /api/reportes/ingresos`, `productividad`, `deudas` e `ingresos/exportar`. Solo Administrador.

- Fechas obligatorias y `desde <= hasta` (salvo deudas); formato `xlsx` o `pdf` (400).
- Deudas: órdenes no anuladas con saldo mayor a 0.
- El archivo exportado tiene los mismos datos que la pantalla.

## Parte F3: reportes en Angular
- Tres pestañas con datos reales, validación de fechas y descarga del archivo (con el token, no con un enlace directo).

## Parte C: entrega final
- [ ] Docker: `docker/docker-compose.yml` con MySQL, backend y frontend, `TZ=America/Lima`.
- [ ] Copia de seguridad diaria (retención de 7 días) y restauración probada y documentada (RNF-14 y 15).
- [ ] SonarQube.
- [ ] Manual de usuario por rol y capturas en los dos README.
- [ ] Diagramas de secuencia (orden, cotización y aprobación, pagos).
- [ ] Expiración del token por inactividad (RNF-02): requiere un endpoint fuera de los 48; decidir.
- [ ] Bloqueo tras 5 intentos fallidos (RNF-09, recomendado): decidir.
- [ ] Pasar en Jira las historias terminadas y consultar los puntos abiertos (usuario inactivo, recuperar contraseña, fecha de ingreso y kilometraje del vehículo).

## Verificación de cada parte
Igual que en el Sprint 2: `mvn test`, probar contra un MySQL desechable con cada rol, `npm run build` y recorrer la pantalla en el navegador.
