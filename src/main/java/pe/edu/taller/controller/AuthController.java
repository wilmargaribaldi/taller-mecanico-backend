package pe.edu.taller.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.taller.dto.LoginRequest;
import pe.edu.taller.dto.LoginResponse;
import pe.edu.taller.dto.UsuarioActual;
import pe.edu.taller.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // POST -> 200 con token | 400 | 401
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    // GET -> 200 con los datos del token | 401
    @GetMapping("/me")
    public UsuarioActual yo(Authentication autenticacion) {
        return authService.actual(autenticacion.getName());
    }
}
