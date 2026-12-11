package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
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
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.entity.OrdenServicio;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.OrdenServicioRepository;

@ExtendWith(MockitoExtension.class)
class OrdenServiceTest {

    @Mock
    OrdenServicioRepository ordenRepository;

    @Mock
    ClienteRepository clienteRepository;

    @InjectMocks
    OrdenService service;

    private static final Pageable PAGINA = PageRequest.of(0, 10);

    @Test
    void clienteInexistenteDaNoEncontradoYNoConsultaOrdenes() {
        when(clienteRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.listarPorCliente(9L, PAGINA)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(ordenRepository, never()).findByVehiculoClienteId(9L, PAGINA);
    }

    @Test
    void devuelveNumeroPlacaFechaYEstado() {
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 1, 9, 30);
        Vehiculo vehiculo = mock(Vehiculo.class);
        when(vehiculo.getPlaca()).thenReturn("ABC-123");
        OrdenServicio orden = mock(OrdenServicio.class);
        when(orden.getCodigo()).thenReturn("OS-0001");
        when(orden.getVehiculo()).thenReturn(vehiculo);
        when(orden.getFechaIngreso()).thenReturn(fecha);
        when(orden.getEstado()).thenReturn("RECIBIDO");
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(ordenRepository.findByVehiculoClienteId(1L, PAGINA)).thenReturn(new PageImpl<>(List.of(orden)));

        List<OrdenResumenResponse> r = service.listarPorCliente(1L, PAGINA).getContent();

        assertThat(r).containsExactly(new OrdenResumenResponse("OS-0001", "ABC-123", fecha, "RECIBIDO"));
    }

    @Test
    void clienteSinOrdenesDevuelveListaVacia() {
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(ordenRepository.findByVehiculoClienteId(1L, PAGINA)).thenReturn(Page.empty());

        assertThat(service.listarPorCliente(1L, PAGINA)).isEmpty();
    }
}
