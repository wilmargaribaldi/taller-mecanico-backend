package pe.edu.taller.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.taller.dto.CotizacionResponse;
import pe.edu.taller.dto.RespuestaCotizacionRequest;
import pe.edu.taller.service.OrdenService;

// Listar y crear van bajo la orden (ver OrdenController).
@RestController
@RequestMapping("/api/cotizaciones")
public class CotizacionController {

    private final OrdenService ordenService;

    public CotizacionController(OrdenService ordenService) {
        this.ordenService = ordenService;
    }

    // PATCH /{id} -> 200 | 400 | 404 | 409 ya respondida u orden cerrada (solo Administrador y Recepcionista)
    @PatchMapping("/{id}")
    public CotizacionResponse responder(@PathVariable Long id, @Valid @RequestBody RespuestaCotizacionRequest request,
            Authentication autenticacion) {
        return ordenService.responderCotizacion(id, request, autenticacion.getName());
    }
}
