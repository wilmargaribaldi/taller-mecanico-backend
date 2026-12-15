package pe.edu.taller.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.LoginRequest;
import pe.edu.taller.dto.LoginResponse;
import pe.edu.taller.dto.UsuarioActual;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.UsuarioRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final UsuarioRepository repository;
    private final long minutos;

    public AuthService(AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
                       UsuarioRepository repository, @Value("${app.jwt.minutos}") long minutos) {
        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.repository = repository;
        this.minutos = minutos;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        // 1. Comprueba correo, clave y que el usuario esté activo. Mismo mensaje en todos los casos
        //    para no revelar si el correo existe o está inactivo.
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.correo(), request.password()));
        } catch (AuthenticationException e) {
            throw ApiException.noAutorizado("Credenciales incorrectas");
        }

        // 2. Arma el token con el usuario, su rol y la hora de vencimiento.
        Usuario usuario = buscar(request.correo());
        String rol = usuario.getRol().getNombre();
        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .subject(usuario.getCorreo())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(minutos, ChronoUnit.MINUTES))
                .claim("roles", List.of(rol))
                .build();

        // 3. Lo firma.
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), datos)).getTokenValue();
        return new LoginResponse(token, usuario.getNombre(), rol);
    }

    @Transactional(readOnly = true)
    public UsuarioActual actual(String correo) {
        Usuario u = buscar(correo);
        return new UsuarioActual(u.getId(), u.getNombre(), u.getCorreo(), u.getRol().getNombre());
    }

    private Usuario buscar(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> ApiException.noAutorizado("Usuario no encontrado"));
    }
}
