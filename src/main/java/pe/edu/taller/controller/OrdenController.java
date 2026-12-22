package pe.edu.taller.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.service.OrdenService;

@RestController
@RequestMapping("/api/ordenes")
public class OrdenController {

    private final OrdenService ordenService;

    public OrdenController(OrdenService ordenService) {
        this.ordenService = ordenService;
    }

    // POST -> 201 | 400 | 404 | 409 sin stock (solo Administrador y Recepcionista, ver SecurityConfig)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenResponse crear(@Valid @RequestBody OrdenRequest request, Authentication autenticacion) {
        return ordenService.crear(request, autenticacion.getName());
    }
}
