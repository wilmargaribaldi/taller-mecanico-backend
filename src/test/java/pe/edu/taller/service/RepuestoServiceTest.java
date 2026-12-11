package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import pe.edu.taller.dto.RepuestoRequest;
import pe.edu.taller.dto.RepuestoResponse;
import pe.edu.taller.entity.Repuesto;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.RepuestoRepository;

@ExtendWith(MockitoExtension.class)
class RepuestoServiceTest {

    @Mock
    RepuestoRepository repository;

    @InjectMocks
    RepuestoService service;

    private static final Pageable PAGINA = PageRequest.of(0, 10);

    private final RepuestoRequest request =
            new RepuestoRequest(" flt-01 ", " Filtro de aceite ", "  ", 10, 3, new BigDecimal("25.50"));

    private static void esperarEstado(Runnable accion, HttpStatus estado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(estado));
    }

    @Test
    void creaRepuestoActivoConCodigoEnMayusculas() {
        when(repository.save(any(Repuesto.class))).thenAnswer(i -> i.getArgument(0));

        RepuestoResponse r = service.crear(request);

        assertThat(r.codigo()).isEqualTo("FLT-01");
        assertThat(r.nombre()).isEqualTo("Filtro de aceite");
        assertThat(r.categoria()).isNull();
        assertThat(r.activo()).isTrue();
        assertThat(r.precioVenta()).isEqualByComparingTo("25.50");
    }

    @Test
    void codigoRepetidoDaConflictoYNoGuarda() {
        when(repository.existsByCodigo("FLT-01")).thenReturn(true);

        esperarEstado(() -> service.crear(request), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void editarConCodigoDeOtroRepuestoDaConflicto() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Repuesto()));
        when(repository.existsByCodigoAndIdNot("FLT-01", 1L)).thenReturn(true);

        esperarEstado(() -> service.actualizar(1L, request), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void repuestoInexistenteDaNoEncontrado() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        esperarEstado(() -> service.obtener(9L), HttpStatus.NOT_FOUND);
        esperarEstado(() -> service.desactivar(9L), HttpStatus.NOT_FOUND);
    }

    @Test
    void desactivarNoBorraSoloMarcaInactivo() {
        Repuesto r = new Repuesto();
        when(repository.findById(1L)).thenReturn(Optional.of(r));

        service.desactivar(1L);

        assertThat(r.getActivo()).isFalse();
        verify(repository).save(r);
        verify(repository, never()).delete(any());
    }

    @Test
    void listarPasaFiltrosEnMinusculasYVaciosEnVezDeNull() {
        when(repository.buscar("filtro", "motor", true, PAGINA)).thenReturn(Page.empty());
        when(repository.buscar("", "", false, PAGINA)).thenReturn(Page.empty());

        assertThat(service.listar(" Filtro ", "MOTOR", true, PAGINA)).isEmpty();
        assertThat(service.listar(null, null, false, PAGINA)).isEmpty();
    }
}
