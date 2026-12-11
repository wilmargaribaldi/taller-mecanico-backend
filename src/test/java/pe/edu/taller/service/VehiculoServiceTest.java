package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
import pe.edu.taller.dto.VehiculoRequest;
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.VehiculoRepository;

@ExtendWith(MockitoExtension.class)
class VehiculoServiceTest {

    @Mock
    VehiculoRepository vehiculoRepository;

    @Mock
    ClienteRepository clienteRepository;

    @Mock
    OrdenServicioRepository ordenRepository;

    @InjectMocks
    VehiculoService service;

    private static final Pageable PAGINA = PageRequest.of(0, 10);

    @Test
    void clienteInexistenteDaNoEncontradoYNoConsultaVehiculos() {
        when(clienteRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.listarPorCliente(9L, PAGINA)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(vehiculoRepository, never()).findByClienteId(9L, PAGINA);
    }

    @Test
    void clienteSinVehiculosDevuelveListaVacia() {
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(vehiculoRepository.findByClienteId(1L, PAGINA)).thenReturn(Page.empty());

        assertThat(service.listarPorCliente(1L, PAGINA)).isEmpty();
    }

    @Test
    void devuelveLosVehiculosConElNombreDelCliente() {
        Cliente cliente = mock(Cliente.class);
        when(cliente.getId()).thenReturn(1L);
        when(cliente.getNombres()).thenReturn("Ana Pérez");
        Vehiculo v = mock(Vehiculo.class);
        when(v.getId()).thenReturn(5L);
        when(v.getCliente()).thenReturn(cliente);
        when(v.getPlaca()).thenReturn("ABC-123");
        when(v.getMarca()).thenReturn("Toyota");
        when(v.getModelo()).thenReturn("Yaris");
        when(v.getAnio()).thenReturn(2020);
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(vehiculoRepository.findByClienteId(1L, PAGINA)).thenReturn(new PageImpl<>(List.of(v)));

        List<VehiculoResponse> r = service.listarPorCliente(1L, PAGINA).getContent();

        assertThat(r).hasSize(1);
        assertThat(r.get(0).clienteId()).isEqualTo(1L);
        assertThat(r.get(0).clienteNombres()).isEqualTo("Ana Pérez");
        assertThat(r.get(0).placa()).isEqualTo("ABC-123");
        assertThat(r.get(0).anio()).isEqualTo(2020);
    }

    private final VehiculoRequest request =
            new VehiculoRequest(1L, " abc-123 ", " Toyota ", "Yaris", 2020, "", " Gasolina ");

    private Cliente cliente() {
        Cliente c = mock(Cliente.class);
        when(c.getId()).thenReturn(1L);
        when(c.getNombres()).thenReturn("Ana Pérez");
        return c;
    }

    private static void esperarEstado(Runnable accion, HttpStatus estado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(estado));
    }

    @Test
    void normalizaLaPlacaAMayusculasSinEspacios() {
        assertThat(VehiculoService.normalizarPlaca(" abc 123 ")).isEqualTo("ABC123");
        assertThat(VehiculoService.normalizarPlaca("1234-ab")).isEqualTo("1234-AB");
    }

    @Test
    void creaVehiculoAsociadoAlClienteYLimpiaCampos() {
        Cliente c = cliente();
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(c));
        when(vehiculoRepository.save(any(Vehiculo.class))).thenAnswer(i -> i.getArgument(0));

        VehiculoResponse r = service.crear(request);

        assertThat(r.clienteId()).isEqualTo(1L);
        assertThat(r.placa()).isEqualTo("ABC-123");
        assertThat(r.marca()).isEqualTo("Toyota");
        assertThat(r.color()).isNull();
        assertThat(r.combustible()).isEqualTo("Gasolina");
    }

    @Test
    void placaRepetidaDaConflictoYNoGuarda() {
        when(vehiculoRepository.existePlaca("ABC123", null)).thenReturn(true);

        esperarEstado(() -> service.crear(request), HttpStatus.CONFLICT);
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void clienteInexistenteAlCrearDaNoEncontrado() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.empty());

        esperarEstado(() -> service.crear(request), HttpStatus.NOT_FOUND);
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void editarConPlacaDeOtroVehiculoDaConflicto() {
        when(vehiculoRepository.findById(5L)).thenReturn(Optional.of(new Vehiculo()));
        when(vehiculoRepository.existePlaca("ABC123", 5L)).thenReturn(true);

        esperarEstado(() -> service.actualizar(5L, request), HttpStatus.CONFLICT);
        verify(vehiculoRepository, never()).save(any());
    }

    @Test
    void editarVehiculoInexistenteDaNoEncontrado() {
        when(vehiculoRepository.findById(5L)).thenReturn(Optional.empty());

        esperarEstado(() -> service.actualizar(5L, request), HttpStatus.NOT_FOUND);
    }

    @Test
    void eliminarVehiculoConOrdenesDaConflictoYNoBorra() {
        Vehiculo v = new Vehiculo();
        when(vehiculoRepository.findById(5L)).thenReturn(Optional.of(v));
        when(ordenRepository.existsByVehiculoId(5L)).thenReturn(true);

        esperarEstado(() -> service.eliminar(5L), HttpStatus.CONFLICT);
        verify(vehiculoRepository, never()).delete(v);
    }

    @Test
    void eliminarVehiculoSinOrdenesLoBorra() {
        Vehiculo v = new Vehiculo();
        when(vehiculoRepository.findById(5L)).thenReturn(Optional.of(v));

        service.eliminar(5L);

        verify(vehiculoRepository).delete(v);
    }

    @Test
    void listarBuscaPorPlacaSinGuionYEnMayusculas() {
        when(vehiculoRepository.buscarPorPlaca("ABC1", PAGINA)).thenReturn(Page.empty());
        when(vehiculoRepository.buscarPorPlaca("", PAGINA)).thenReturn(Page.empty());

        assertThat(service.listar(" abc-1 ", PAGINA)).isEmpty();
        assertThat(service.listar(null, PAGINA)).isEmpty();
    }
}
