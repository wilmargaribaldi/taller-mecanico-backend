package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.UsuarioEdicion;
import pe.edu.taller.dto.UsuarioRequest;
import pe.edu.taller.dto.UsuarioResponse;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.RolRepository;
import pe.edu.taller.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    UsuarioRepository repository;
    @Mock
    RolRepository rolRepository;

    // BCrypt real: así la prueba comprueba que lo guardado es un hash y no la contraseña.
    PasswordEncoder encoder = new BCryptPasswordEncoder();
    UsuarioService service;

    private static final Pageable PAGINA = PageRequest.of(0, 10);

    private final UsuarioRequest request = new UsuarioRequest(" Ana Pérez ", " Ana@Taller.com ", "secreto123", 2);
    private final UsuarioEdicion edicion = new UsuarioEdicion("Ana Pérez", "ana@taller.com", 2);

    @BeforeEach
    void preparar() {
        service = new UsuarioService(repository, rolRepository, encoder);
    }

    private static void esperarEstado(Runnable accion, HttpStatus estado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(estado));
    }

    private static Usuario usuario(String correo) {
        Usuario u = new Usuario();
        u.setCorreo(correo);
        u.setActivo(true);
        return u;
    }

    @Test
    void creaUsuarioActivoConHashYCorreoEnMinusculas() {
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(rolRepository.findById(2)).thenReturn(Optional.of(new Rol()));

        UsuarioResponse r = service.crear(request);

        assertThat(r.correo()).isEqualTo("ana@taller.com");
        assertThat(r.nombre()).isEqualTo("Ana Pérez");
        assertThat(r.activo()).isTrue();
        org.mockito.ArgumentCaptor<Usuario> guardado = org.mockito.ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(guardado.capture());
        assertThat(guardado.getValue().getPasswordHash()).isNotEqualTo("secreto123");
        assertThat(encoder.matches("secreto123", guardado.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void correoRepetidoDaConflictoYNoGuarda() {
        when(repository.existsByCorreo("ana@taller.com")).thenReturn(true);

        esperarEstado(() -> service.crear(request), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void rolInexistenteDa400YNoGuarda() {
        when(rolRepository.findById(2)).thenReturn(Optional.empty());

        esperarEstado(() -> service.crear(request), HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    @Test
    void editarConCorreoDeOtroUsuarioDaConflicto() {
        when(repository.findById(1L)).thenReturn(Optional.of(usuario("ana@taller.com")));
        when(repository.existsByCorreoAndIdNot("ana@taller.com", 1L)).thenReturn(true);

        esperarEstado(() -> service.actualizar(1L, edicion), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void editarCambiaElRolYConservaLaContrasena() {
        Usuario u = usuario("ana@taller.com");
        u.setPasswordHash("hash-original");
        Rol mecanico = new Rol();
        when(repository.findById(1L)).thenReturn(Optional.of(u));
        when(rolRepository.findById(2)).thenReturn(Optional.of(mecanico));
        when(repository.save(u)).thenReturn(u);

        service.actualizar(1L, edicion);

        assertThat(u.getRol()).isSameAs(mecanico);
        assertThat(u.getPasswordHash()).isEqualTo("hash-original");
    }

    @Test
    void usuarioInexistenteDaNoEncontrado() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        esperarEstado(() -> service.obtener(9L), HttpStatus.NOT_FOUND);
        esperarEstado(() -> service.desactivar(9L, "admin@taller.com"), HttpStatus.NOT_FOUND);
    }

    @Test
    void desactivarNoBorraSoloMarcaInactivo() {
        Usuario u = usuario("ana@taller.com");
        when(repository.findById(1L)).thenReturn(Optional.of(u));

        service.desactivar(1L, "admin@taller.com");

        assertThat(u.getActivo()).isFalse();
        verify(repository).save(u);
        verify(repository, never()).delete(any());
    }

    @Test
    void noPuedeDesactivarseASiMismo() {
        when(repository.findById(1L)).thenReturn(Optional.of(usuario("admin@taller.com")));

        esperarEstado(() -> service.desactivar(1L, "Admin@Taller.com"), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void listarMecanicosPideSoloActivosConRolMecanicoYDevuelveIdYNombre() {
        Usuario u = usuario("ana@taller.com");
        org.springframework.test.util.ReflectionTestUtils.setField(u, "id", 5L);
        u.setNombre("Ana");
        when(repository.findByActivoTrueAndRolNombreOrderByNombre("MECANICO")).thenReturn(java.util.List.of(u));

        assertThat(service.listarMecanicos()).containsExactly(new MecanicoResponse(5L, "Ana"));
    }

    @Test
    void listarPasaFiltrosEnFormaNormalizadaYVaciosEnVezDeNull() {
        when(repository.buscar("ana", "MECANICO", PAGINA)).thenReturn(Page.empty());
        when(repository.buscar("", "", PAGINA)).thenReturn(Page.empty());

        assertThat(service.listar(" Ana ", "mecanico", PAGINA)).isEmpty();
        assertThat(service.listar(null, null, PAGINA)).isEmpty();
    }
}
