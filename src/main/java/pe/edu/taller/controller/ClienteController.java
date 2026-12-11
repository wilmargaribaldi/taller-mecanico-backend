package pe.edu.taller.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import pe.edu.taller.dto.ClienteRequest;
import pe.edu.taller.dto.ClienteResponse;
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.service.ClienteService;
import pe.edu.taller.service.OrdenService;
import pe.edu.taller.service.VehiculoService;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final VehiculoService vehiculoService;
    private final OrdenService ordenService;

    public ClienteController(ClienteService clienteService, VehiculoService vehiculoService,
            OrdenService ordenService) {
        this.clienteService = clienteService;
        this.vehiculoService = vehiculoService;
        this.ordenService = ordenService;
    }

    // GET ?buscar=&page=0&size=10 -> 200 | 400 si sort no existe
    @GetMapping
    public Page<ClienteResponse> listar(@RequestParam(required = false) String buscar,
            @PageableDefault(sort = {"nombres", "id"}) Pageable pageable) {
        return clienteService.listar(buscar, pageable);
    }

    // GET /{id} -> 200 | 404
    @GetMapping("/{id}")
    public ClienteResponse obtener(@PathVariable Long id) {
        return clienteService.obtener(id);
    }

    // POST -> 201 | 400 | 409
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest request) {
        return clienteService.crear(request);
    }

    // PUT /{id} -> 200 | 400 | 404 | 409
    @PutMapping("/{id}")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizar(id, request);
    }

    // DELETE /{id} -> 204 | 404 | 409 si tiene vehículos
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        clienteService.eliminar(id);
    }

    // GET /{id}/vehiculos?page=0&size=10 -> 200 | 404
    @GetMapping("/{id}/vehiculos")
    public Page<VehiculoResponse> vehiculos(@PathVariable Long id, @PageableDefault(sort = "placa") Pageable pageable) {
        return vehiculoService.listarPorCliente(id, pageable);
    }

    // GET /{id}/ordenes?page=0&size=10 -> 200 | 404 (las más recientes primero)
    @GetMapping("/{id}/ordenes")
    public Page<OrdenResumenResponse> ordenes(@PathVariable Long id,
            @PageableDefault(sort = {"fechaIngreso", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return ordenService.listarPorCliente(id, pageable);
    }
}
