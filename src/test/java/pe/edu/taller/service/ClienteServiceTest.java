package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import pe.edu.taller.dto.ClienteRequest;
import pe.edu.taller.dto.ClienteResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.VehiculoRepository;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    ClienteRepository repository;

    @Mock
    VehiculoRepository vehiculoRepository;

    @InjectMocks
    ClienteService service;

    private final ClienteRequest request =
            new ClienteRequest("DNI", " 12345678 ", " Ana Pérez ", "987654321", "ana@mail.com", "Av. Lima 1");

    @Test
    void creaClienteYLimpiaEspacios() {
        when(repository.existsByNumeroDocumento("12345678")).thenReturn(false);
        when(repository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteResponse r = service.crear(request);

        assertThat(r.numeroDocumento()).isEqualTo("12345678");
        assertThat(r.nombres()).isEqualTo("Ana Pérez");
    }

    @Test
    void guardaOpcionalesVaciosComoNullYTipoEnMayusculas() {
        when(repository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        ClienteResponse r = service.crear(
                new ClienteRequest(" dni ", "12345678", "Ana", " 987654321 ", "  ", "  Av. Lima 1 "));

        assertThat(r.tipoDocumento()).isEqualTo("DNI");
        assertThat(r.telefono()).isEqualTo("987654321");
        assertThat(r.correo()).isNull();
        assertThat(r.direccion()).isEqualTo("Av. Lima 1");
    }

    @Test
    void listarSinTextoUsaFindAll() {
        Pageable pagina = PageRequest.of(0, 10);
        when(repository.findAll(pagina)).thenReturn(Page.empty());

        assertThat(service.listar(null, pagina)).isEmpty();
        assertThat(service.listar("   ", pagina)).isEmpty();
        verify(repository, times(2)).findAll(pagina);
    }

    @Test
    void listarConTextoLoRecortaYFiltraPorNombreODocumento() {
        Pageable pagina = PageRequest.of(0, 10);
        Cliente ana = new Cliente();
        ana.setNombres("Ana Pérez");
        when(repository.findByNombresContainingIgnoreCaseOrNumeroDocumentoContaining("ana", "ana", pagina))
                .thenReturn(new PageImpl<>(List.of(ana)));

        assertThat(service.listar(" ana ", pagina).getContent()).extracting(ClienteResponse::nombres)
                .containsExactly("Ana Pérez");
        verify(repository, never()).findAll(pagina);
    }

    @Test
    void creaConDocumentoRepetidoDaConflictoYNoGuarda() {
        when(repository.existsByNumeroDocumento("12345678")).thenReturn(true);

        assertThatThrownBy(() -> service.crear(request)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(repository, never()).save(any());
    }

    @Test
    void actualizaConDocumentoDeOtroClienteDaConflicto() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Cliente()));
        when(repository.existsByNumeroDocumentoAndIdNot("12345678", 1L)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizar(1L, request)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(repository, never()).save(any());
    }

    @Test
    void actualizaClienteExistente() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Cliente()));
        when(repository.existsByNumeroDocumentoAndIdNot("12345678", 1L)).thenReturn(false);
        when(repository.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));

        assertThat(service.actualizar(1L, request).nombres()).isEqualTo("Ana Pérez");
    }

    @Test
    void clienteInexistenteDaNoEncontradoEnObtenerActualizarYEliminar() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThat(estado(() -> service.obtener(9L))).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(estado(() -> service.actualizar(9L, request))).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(estado(() -> service.eliminar(9L))).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void noEliminaClienteConVehiculos() {
        Cliente cliente = new Cliente();
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(vehiculoRepository.existsByClienteId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(repository, never()).delete(any());
    }

    @Test
    void eliminaClienteSinVehiculos() {
        Cliente cliente = new Cliente();
        when(repository.findById(1L)).thenReturn(Optional.of(cliente));
        when(vehiculoRepository.existsByClienteId(1L)).thenReturn(false);

        service.eliminar(1L);

        verify(repository).delete(cliente);
    }

    private HttpStatus estado(Runnable accion) {
        try {
            accion.run();
        } catch (ApiException e) {
            return e.getStatus();
        }
        return null;
    }
}
