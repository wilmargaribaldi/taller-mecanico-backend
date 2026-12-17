package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    UsuarioRepository repository;

    @InjectMocks
    UsuarioDetailsService service;

    private Usuario usuario(boolean activo) {
        Rol rol = mock(Rol.class);
        when(rol.getNombre()).thenReturn("MECANICO");
        Usuario u = mock(Usuario.class);
        when(u.getRol()).thenReturn(rol);
        when(u.getCorreo()).thenReturn("mec@taller.pe");
        when(u.getPasswordHash()).thenReturn("hash");
        when(u.getActivo()).thenReturn(activo);
        return u;
    }

    @Test
    void usuarioActivoSeCargaConSuRol() {
        Usuario u = usuario(true);
        when(repository.findByCorreo("mec@taller.pe")).thenReturn(Optional.of(u));

        UserDetails d = service.loadUserByUsername("mec@taller.pe");

        assertThat(d.isEnabled()).isTrue();
        assertThat(d.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_MECANICO");
    }

    @Test
    void usuarioInactivoQuedaDeshabilitado() {
        Usuario u = usuario(false);
        when(repository.findByCorreo("mec@taller.pe")).thenReturn(Optional.of(u));

        assertThat(service.loadUserByUsername("mec@taller.pe").isEnabled()).isFalse();
    }

    @Test
    void correoInexistenteLanzaUsernameNotFound() {
        when(repository.findByCorreo("nadie@taller.pe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("nadie@taller.pe"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
