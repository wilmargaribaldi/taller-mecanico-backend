package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import pe.edu.taller.dto.ServicioRequest;
import pe.edu.taller.dto.ServicioResponse;
import pe.edu.taller.entity.Servicio;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ServicioRepository;

@ExtendWith(MockitoExtension.class)
class ServicioServiceTest {

    @Mock
    ServicioRepository repository;

    @InjectMocks
    ServicioService service;

    private final ServicioRequest request =
            new ServicioRequest(" Cambio de aceite ", "  ", new BigDecimal("80.00"));

    private static void esperarEstado(Runnable accion, HttpStatus estado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(estado));
    }

    @Test
    void creaServicioActivoYLimpiaTextos() {
        when(repository.save(any(Servicio.class))).thenAnswer(i -> i.getArgument(0));

        ServicioResponse r = service.crear(request);

        assertThat(r.nombre()).isEqualTo("Cambio de aceite");
        assertThat(r.descripcion()).isNull();
        assertThat(r.precioBase()).isEqualByComparingTo("80.00");
        assertThat(r.activo()).isTrue();
    }

    @Test
    void nombreRepetidoDaConflictoYNoGuarda() {
        when(repository.existsByNombreIgnoreCase("Cambio de aceite")).thenReturn(true);

        esperarEstado(() -> service.crear(request), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void editarConNombreDeOtroServicioDaConflicto() {
        when(repository.findById(1)).thenReturn(Optional.of(new Servicio()));
        when(repository.existsByNombreIgnoreCaseAndIdNot("Cambio de aceite", 1)).thenReturn(true);

        esperarEstado(() -> service.actualizar(1, request), HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void servicioInexistenteDaNoEncontrado() {
        when(repository.findById(9)).thenReturn(Optional.empty());

        esperarEstado(() -> service.actualizar(9, request), HttpStatus.NOT_FOUND);
        esperarEstado(() -> service.desactivar(9), HttpStatus.NOT_FOUND);
    }

    @Test
    void desactivarNoBorraSoloMarcaInactivo() {
        Servicio s = new Servicio();
        when(repository.findById(1)).thenReturn(Optional.of(s));

        service.desactivar(1);

        assertThat(s.getActivo()).isFalse();
        verify(repository).save(s);
        verify(repository, never()).delete(any());
    }

    @Test
    void listarPasaElTextoEnMinusculasYVacioEnVezDeNull() {
        when(repository.buscar("aceite")).thenReturn(List.of(new Servicio()));
        when(repository.buscar("")).thenReturn(List.of());

        assertThat(service.listar(" Aceite ")).hasSize(1);
        assertThat(service.listar(null)).isEmpty();
    }
}
