package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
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
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.VehiculoRepository;

@ExtendWith(MockitoExtension.class)
class VehiculoServiceTest {

    @Mock
    VehiculoRepository vehiculoRepository;

    @Mock
    ClienteRepository clienteRepository;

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
}
