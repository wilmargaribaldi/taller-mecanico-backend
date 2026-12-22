package pe.edu.taller.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.taller.dto.AnulacionRequest;
import pe.edu.taller.dto.CotizacionRequest;
import pe.edu.taller.dto.CotizacionResponse;
import pe.edu.taller.dto.DiagnosticoRequest;
import pe.edu.taller.dto.EstadoRequest;
import pe.edu.taller.dto.HistorialResponse;
import pe.edu.taller.dto.OrdenEdicion;
import pe.edu.taller.dto.OrdenListadoResponse;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.dto.RepuestoAgregadoResponse;
import pe.edu.taller.service.OrdenService;

@RestController
@RequestMapping("/api/ordenes")
public class OrdenController {

    private final OrdenService ordenService;

    public OrdenController(OrdenService ordenService) {
        this.ordenService = ordenService;
    }

    // GET ?buscar=&estado=&mecanicoId=&desde=&hasta=&page=0&size=10 -> 200 | 400 (las más recientes primero)
    @GetMapping
    public Page<OrdenListadoResponse> listar(@RequestParam(required = false) String buscar,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Long mecanicoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @PageableDefault(sort = {"fechaIngreso", "id"}, direction = Sort.Direction.DESC) Pageable pageable,
            Authentication autenticacion) {
        return ordenService.listar(buscar, estado, mecanicoId, desde, hasta, pageable, autenticacion.getName());
    }

    // GET /{id} -> 200 | 403 orden de otro mecánico | 404
    @GetMapping("/{id}")
    public OrdenResponse obtener(@PathVariable Long id, Authentication autenticacion) {
        return ordenService.obtener(id, autenticacion.getName());
    }

    // POST -> 201 | 400 | 404 | 409 sin stock (solo Administrador y Recepcionista, ver SecurityConfig)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenResponse crear(@Valid @RequestBody OrdenRequest request, Authentication autenticacion) {
        return ordenService.crear(request, autenticacion.getName());
    }

    // PUT /{id} -> 200 | 400 | 404 | 409 orden cerrada (solo Administrador y Recepcionista, ver SecurityConfig)
    @PutMapping("/{id}")
    public OrdenResponse editar(@PathVariable Long id, @Valid @RequestBody OrdenEdicion request) {
        return ordenService.editar(id, request);
    }

    // PATCH /{id}/estado -> 200 | 400 | 403 | 404 | 409 (qué rol pide cada estado lo controla OrdenService)
    @PatchMapping("/{id}/estado")
    public OrdenResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest request,
            Authentication autenticacion) {
        return ordenService.cambiarEstado(id, request, autenticacion.getName());
    }

    // PATCH /{id}/diagnostico -> 200 | 400 | 403 | 404 | 409 (Administrador o el Mecánico asignado)
    @PatchMapping("/{id}/diagnostico")
    public OrdenResponse diagnosticar(@PathVariable Long id, @Valid @RequestBody DiagnosticoRequest request,
            Authentication autenticacion) {
        return ordenService.diagnosticar(id, request, autenticacion.getName());
    }

    // PATCH /{id}/anular -> 200 | 400 | 404 | 409 orden cerrada (solo Administrador, ver SecurityConfig)
    @PatchMapping("/{id}/anular")
    public OrdenResponse anular(@PathVariable Long id, @Valid @RequestBody AnulacionRequest request,
            Authentication autenticacion) {
        return ordenService.anular(id, request, autenticacion.getName());
    }

    // POST /{id}/repuestos -> 201 | 400 | 403 | 404 | 409 sin stock u orden LISTA o cerrada
    @PostMapping("/{id}/repuestos")
    @ResponseStatus(HttpStatus.CREATED)
    public RepuestoAgregadoResponse agregarRepuesto(@PathVariable Long id,
            @Valid @RequestBody OrdenRequest.Repuesto request, Authentication autenticacion) {
        return ordenService.agregarRepuesto(id, request, autenticacion.getName());
    }

    // DELETE /{id}/repuestos/{detalleId} -> 204 | 403 | 404 | 409 orden cerrada
    @DeleteMapping("/{id}/repuestos/{detalleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitarRepuesto(@PathVariable Long id, @PathVariable Long detalleId,
            Authentication autenticacion) {
        ordenService.quitarRepuesto(id, detalleId, autenticacion.getName());
    }

    // GET /{id}/cotizaciones?page=0&size=10 -> 200 | 404 (solo Administrador y Recepcionista, ver SecurityConfig)
    @GetMapping("/{id}/cotizaciones")
    public Page<CotizacionResponse> cotizaciones(@PathVariable Long id,
            @PageableDefault(sort = "id") Pageable pageable) {
        return ordenService.listarCotizaciones(id, pageable);
    }

    // POST /{id}/cotizaciones -> 201 | 400 | 404 | 409 ya hay una pendiente o el estado no admite cotizar
    @PostMapping("/{id}/cotizaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public CotizacionResponse cotizar(@PathVariable Long id, @Valid @RequestBody CotizacionRequest request,
            Authentication autenticacion) {
        return ordenService.cotizar(id, request, autenticacion.getName());
    }

    // GET /{id}/historial?page=0&size=50 -> 200 | 403 | 404 (en orden cronológico)
    @GetMapping("/{id}/historial")
    public Page<HistorialResponse> historial(@PathVariable Long id,
            @PageableDefault(sort = "id", size = 50) Pageable pageable, Authentication autenticacion) {
        return ordenService.historial(id, pageable, autenticacion.getName());
    }
}
