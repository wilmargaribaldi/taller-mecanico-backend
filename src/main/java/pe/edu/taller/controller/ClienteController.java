package pe.edu.taller.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.service.ClienteService;
import pe.edu.taller.service.VehiculoService;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;
    private final VehiculoService vehiculoService;

    public ClienteController(ClienteService clienteService, VehiculoService vehiculoService) {
        this.clienteService = clienteService;
        this.vehiculoService = vehiculoService;
    }

    // GET ?buscar=&page=0&size=10 -> 200
    @GetMapping
    public Page<ClienteResponse> listar(@RequestParam(required = false) String buscar, Pageable pageable) {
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

    // GET /{id}/vehiculos -> 200 | 404
    @GetMapping("/{id}/vehiculos")
    public List<VehiculoResponse> vehiculos(@PathVariable Long id) {
        return vehiculoService.listarPorCliente(id);
    }
}
