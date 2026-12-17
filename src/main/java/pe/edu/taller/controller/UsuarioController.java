package pe.edu.taller.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.UsuarioEdicion;
import pe.edu.taller.dto.UsuarioRequest;
import pe.edu.taller.dto.UsuarioResponse;
import pe.edu.taller.service.UsuarioService;

// Solo Administrador, salvo /mecanicos (ver SecurityConfig).
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // GET ?buscar=&rol=MECANICO&page=0&size=10 -> 200 (activos e inactivos) | 400 si sort no existe
    @GetMapping
    public Page<UsuarioResponse> listar(@RequestParam(required = false) String buscar,
                                        @RequestParam(required = false) String rol,
                                        @PageableDefault(sort = {"nombre", "id"}) Pageable pageable) {
        return usuarioService.listar(buscar, rol, pageable);
    }

    // GET /mecanicos -> 200 (solo activos con rol MECANICO; también lo usa la Recepcionista, ver SecurityConfig)
    @GetMapping("/mecanicos")
    public List<MecanicoResponse> mecanicos() {
        return usuarioService.listarMecanicos();
    }

    // GET /{id} -> 200 | 404
    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return usuarioService.obtener(id);
    }

    // POST -> 201 (queda activo, sin contraseña en la respuesta) | 400 (incluye rol inexistente) | 409 correo repetido
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest request) {
        return usuarioService.crear(request);
    }

    // PUT /{id} -> 200 | 400 | 404 | 409
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioEdicion request) {
        return usuarioService.actualizar(id, request);
    }

    // DELETE /{id} -> 204 | 404 | 409 si es el propio usuario (no se borra, queda inactivo)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id, Authentication autenticacion) {
        usuarioService.desactivar(id, autenticacion.getName());
    }
}
