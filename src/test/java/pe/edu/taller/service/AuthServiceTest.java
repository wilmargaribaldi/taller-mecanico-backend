package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import pe.edu.taller.dto.LoginRequest;
import pe.edu.taller.dto.LoginResponse;
import pe.edu.taller.dto.UsuarioActual;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    AuthenticationManager authenticationManager;

    @Mock
    JwtEncoder jwtEncoder;

    @Mock
    UsuarioRepository repository;

    AuthService service;

    private final LoginRequest request = new LoginRequest("admin@taller.pe", "Admin123!");

    @BeforeEach
    void preparar() {
        service = new AuthService(authenticationManager, jwtEncoder, repository, 30);
    }

    private Usuario usuario() {
        Rol rol = mock(Rol.class);
        when(rol.getNombre()).thenReturn("ADMINISTRADOR");
        Usuario u = mock(Usuario.class);
        when(u.getRol()).thenReturn(rol);
        when(u.getNombre()).thenReturn("Administrador");
        when(u.getCorreo()).thenReturn("admin@taller.pe");
        return u;
    }

    @Test
    void loginCorrectoDevuelveTokenConRolYVencimientoEn30Minutos() {
        Usuario u = usuario();
        when(repository.findByCorreo("admin@taller.pe")).thenReturn(Optional.of(u));
        when(jwtEncoder.encode(any())).thenReturn(
                Jwt.withTokenValue("token-firmado").header("alg", "HS256").subject("x").build());

        LoginResponse r = service.login(request);

        assertThat(r.token()).isEqualTo("token-firmado");
        assertThat(r.nombre()).isEqualTo("Administrador");
        assertThat(r.rol()).isEqualTo("ADMINISTRADOR");

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());
        var claims = captor.getValue().getClaims();
        assertThat(claims.getSubject()).isEqualTo("admin@taller.pe");
        assertThat(claims.<List<String>>getClaim("roles")).containsExactly("ADMINISTRADOR");
        assertThat(Duration.between(claims.getIssuedAt(), claims.getExpiresAt())).isEqualTo(Duration.ofMinutes(30));
        assertThat(claims.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void credencialesIncorrectasDan401ConElMismoMensajeQueUnUsuarioInactivo() {
        for (AuthenticationException causa : List.of(
                new BadCredentialsException("mala"), new DisabledException("inactivo"))) {
            doThrow(causa).when(authenticationManager).authenticate(any());

            assertThatThrownBy(() -> service.login(request)).isInstanceOfSatisfying(ApiException.class, e -> {
                assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(e.getMessage()).isEqualTo("Credenciales incorrectas");
            });
        }
        verify(jwtEncoder, never()).encode(any());
    }

    @Test
    void actualDevuelveLosDatosDelUsuario() {
        Usuario u = usuario();
        when(u.getId()).thenReturn(7L);
        when(repository.findByCorreo("admin@taller.pe")).thenReturn(Optional.of(u));

        assertThat(service.actual("admin@taller.pe"))
                .isEqualTo(new UsuarioActual(7L, "Administrador", "admin@taller.pe", "ADMINISTRADOR"));
    }

    @Test
    void actualConCorreoInexistenteDa401() {
        when(repository.findByCorreo("nadie@taller.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actual("nadie@taller.pe")).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
