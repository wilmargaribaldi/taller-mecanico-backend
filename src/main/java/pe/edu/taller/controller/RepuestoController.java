package pe.edu.taller.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.taller.dto.RepuestoRequest;
import pe.edu.taller.dto.RepuestoResponse;
import pe.edu.taller.service.RepuestoService;

@RestController
@RequestMapping("/api/repuestos")
public class RepuestoController {

    private final RepuestoService repuestoService;

    public RepuestoController(RepuestoService repuestoService) {
        this.repuestoService = repuestoService;
    }

    // GET ?buscar=&categoria=&stockBajo=false&page=0&size=10 -> 200 (solo activos) | 400 si sort no existe
    @GetMapping
    public Page<RepuestoResponse> listar(@RequestParam(required = false) String buscar,
                                         @RequestParam(required = false) String categoria,
                                         @RequestParam(defaultValue = "false") boolean stockBajo,
                                         @PageableDefault(sort = {"nombre", "id"}) Pageable pageable) {
        return repuestoService.listar(buscar, categoria, stockBajo, pageable);
    }

    // GET /{id} -> 200 | 404
    @GetMapping("/{id}")
    public RepuestoResponse obtener(@PathVariable Long id) {
        return repuestoService.obtener(id);
    }

    // POST -> 201 | 400 | 409
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepuestoResponse crear(@Valid @RequestBody RepuestoRequest request) {
        return repuestoService.crear(request);
    }

    // PUT /{id} -> 200 | 400 | 404 | 409
    @PutMapping("/{id}")
    public RepuestoResponse actualizar(@PathVariable Long id, @Valid @RequestBody RepuestoRequest request) {
        return repuestoService.actualizar(id, request);
    }

    // DELETE /{id} -> 204 | 404 (no se borra, queda inactivo)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id) {
        repuestoService.desactivar(id);
    }
}
