package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.entity.OrdenServicio;
import pe.edu.taller.entity.Repuesto;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Servicio;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.RepuestoRepository;
import pe.edu.taller.repository.ServicioRepository;
import pe.edu.taller.repository.UsuarioRepository;
import pe.edu.taller.repository.VehiculoRepository;

@ExtendWith(MockitoExtension.class)
class OrdenServiceTest {

    @Mock
    OrdenServicioRepository ordenRepository;

    @Mock
    ClienteRepository clienteRepository;

    @Mock
    VehiculoRepository vehiculoRepository;

    @Mock
    UsuarioRepository usuarioRepository;

    @Mock
    ServicioRepository servicioRepository;

    @Mock
    RepuestoRepository repuestoRepository;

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
        when(orden.getId()).thenReturn(5L);
        when(orden.getCodigo()).thenReturn("OS-0001");
        when(orden.getVehiculo()).thenReturn(vehiculo);
        when(orden.getFechaIngreso()).thenReturn(fecha);
        when(orden.getEstado()).thenReturn("RECIBIDO");
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(ordenRepository.findByVehiculoClienteId(1L, PAGINA)).thenReturn(new PageImpl<>(List.of(orden)));

        List<OrdenResumenResponse> r = service.listarPorCliente(1L, PAGINA).getContent();

        assertThat(r).containsExactly(new OrdenResumenResponse(5L, "OS-0001", "ABC-123", fecha, "RECIBIDO"));
    }

    @Test
    void clienteSinOrdenesDevuelveListaVacia() {
        when(clienteRepository.existsById(1L)).thenReturn(true);
        when(ordenRepository.findByVehiculoClienteId(1L, PAGINA)).thenReturn(Page.empty());

        assertThat(service.listarPorCliente(1L, PAGINA)).isEmpty();
    }

    // ---- Crear orden ----

    private static final String RECEPCION = "recepcion@taller.pe";

    private final Usuario mecanico = usuario(3L, "MECANICO", true);
    private final Servicio servicio = servicio(1, "80.00", true);
    private final Repuesto repuesto = repuesto(7L, "25.50", true);

    private static Usuario usuario(Long id, String rol, boolean activo) {
        Rol r = mock(Rol.class);
        lenient().when(r.getNombre()).thenReturn(rol);
        Usuario u = new Usuario();
        u.setRol(r);
        u.setNombre("Usuario " + id);
        u.setActivo(activo);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private static Servicio servicio(Integer id, String precio, boolean activo) {
        Servicio s = new Servicio();
        s.setNombre("Cambio de aceite");
        s.setPrecioBase(new BigDecimal(precio));
        s.setActivo(activo);
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    private static Repuesto repuesto(Long id, String precio, boolean activo) {
        Repuesto r = new Repuesto();
        r.setNombre("Filtro");
        r.setPrecioVenta(new BigDecimal(precio));
        r.setActivo(activo);
        ReflectionTestUtils.setField(r, "id", id);
        return r;
    }

    // Datos válidos; cada prueba cambia solo lo que rompe.
    private void datosValidos() {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setCliente(new Cliente());
        ReflectionTestUtils.setField(vehiculo, "id", 2L);
        Usuario recepcionista = usuario(2L, "RECEPCIONISTA", true);
        lenient().when(usuarioRepository.findByCorreo(RECEPCION)).thenReturn(Optional.of(recepcionista));
        lenient().when(vehiculoRepository.findById(2L)).thenReturn(Optional.of(vehiculo));
        lenient().when(usuarioRepository.findById(3L)).thenReturn(Optional.of(mecanico));
        lenient().when(servicioRepository.findById(1)).thenReturn(Optional.of(servicio));
        lenient().when(repuestoRepository.findById(7L)).thenReturn(Optional.of(repuesto));
        lenient().when(repuestoRepository.descontarStock(7L, 2)).thenReturn(1);
        lenient().when(ordenRepository.save(any())).thenAnswer(i -> {
            ReflectionTestUtils.setField(i.getArgument(0, OrdenServicio.class), "id", 12L);
            return i.getArgument(0);
        });
    }

    private static OrdenRequest peticion(int kilometraje) {
        return new OrdenRequest(2L, 3L, kilometraje, "El motor hace ruido", "NORMAL", LocalDate.now(),
                List.of(new OrdenRequest.Servicio(1, null)), List.of(new OrdenRequest.Repuesto(7L, 2)));
    }

    private void esperaError(HttpStatus status) {
        assertThatThrownBy(() -> service.crear(peticion(1000), RECEPCION))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(status));
        verify(ordenRepository, never()).save(any());
    }

    @Test
    void creaOrdenRecibidaConCodigoTotalEHistorial() {
        datosValidos();

        OrdenResponse r = service.crear(peticion(1000), RECEPCION);

        assertThat(r.codigo()).isEqualTo("OS-000012");
        assertThat(r.estado()).isEqualTo("RECIBIDO");
        // 80.00 del servicio (cantidad por defecto 1) + 2 x 25.50 de repuestos.
        assertThat(r.total()).isEqualByComparingTo("131.00");
        assertThat(r.saldo()).isEqualByComparingTo("131.00");
        assertThat(r.servicios()).singleElement().extracting(OrdenResponse.Servicio::precio)
                .isEqualTo(new BigDecimal("80.00"));
        verify(repuestoRepository).descontarStock(7L, 2);
        ArgumentCaptor<OrdenServicio> orden = ArgumentCaptor.forClass(OrdenServicio.class);
        verify(ordenRepository).save(orden.capture());
        assertThat(orden.getValue().getHistorial()).singleElement().satisfies(h -> {
            assertThat(h.getEstado()).isEqualTo("RECIBIDO");
            assertThat(h.getUsuario().getId()).isEqualTo(2L);
        });
    }

    @Test
    void sinStockSuficienteDaConflicto() {
        datosValidos();
        when(repuestoRepository.descontarStock(7L, 2)).thenReturn(0);

        esperaError(HttpStatus.CONFLICT);
    }

    @Test
    void kilometrajeMenorAlUltimoEsInvalido() {
        datosValidos();
        when(ordenRepository.kilometrajeMaximo(2L)).thenReturn(1001);

        esperaError(HttpStatus.BAD_REQUEST);
    }

    @Test
    void kilometrajeIgualAlUltimoSeAcepta() {
        datosValidos();
        when(ordenRepository.kilometrajeMaximo(2L)).thenReturn(1000);

        assertThat(service.crear(peticion(1000), RECEPCION).kilometraje()).isEqualTo(1000);
    }

    @Test
    void mecanicoInactivoEsInvalido() {
        datosValidos();
        mecanico.setActivo(false);

        esperaError(HttpStatus.BAD_REQUEST);
    }

    @Test
    void usuarioQueNoEsMecanicoEsInvalido() {
        datosValidos();
        Usuario otro = usuario(3L, "RECEPCIONISTA", true);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(otro));

        esperaError(HttpStatus.BAD_REQUEST);
    }

    @Test
    void servicioDesactivadoEsInvalido() {
        datosValidos();
        servicio.setActivo(false);

        esperaError(HttpStatus.BAD_REQUEST);
    }

    @Test
    void repuestoDesactivadoEsInvalidoYNoDescuenta() {
        datosValidos();
        repuesto.setActivo(false);

        esperaError(HttpStatus.BAD_REQUEST);
        verify(repuestoRepository, never()).descontarStock(7L, 2);
    }

    @Test
    void vehiculoInexistenteDaNoEncontrado() {
        datosValidos();
        when(vehiculoRepository.findById(2L)).thenReturn(Optional.empty());

        esperaError(HttpStatus.NOT_FOUND);
    }

    // ---- Listar y ver ----

    private static final String CORREO_MECANICO = "mecanico@taller.pe";

    private void entra(String correo, Usuario usuario) {
        when(usuarioRepository.findByCorreo(correo)).thenReturn(Optional.of(usuario));
    }

    private static OrdenServicio nuevaOrden(Usuario asignado) {
        Cliente cliente = new Cliente();
        cliente.setNombres("Ana");
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setCliente(cliente);
        vehiculo.setPlaca("ABC-123");
        OrdenServicio orden = new OrdenServicio();
        orden.setVehiculo(vehiculo);
        orden.setMecanico(asignado);
        return orden;
    }

    private OrdenServicio ordenDe(Usuario asignado) {
        OrdenServicio orden = nuevaOrden(asignado);
        orden.setTotal(new BigDecimal("100.00"));
        ReflectionTestUtils.setField(orden, "id", 12L);
        when(ordenRepository.findById(12L)).thenReturn(Optional.of(orden));
        return orden;
    }

    @Test
    void mecanicoNoPuedeVerLaOrdenDeOtro() {
        entra(CORREO_MECANICO, mecanico);
        ordenDe(usuario(4L, "MECANICO", true));

        assertThatThrownBy(() -> service.obtener(12L, CORREO_MECANICO)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void mecanicoVeSuOrdenConPagadoYSaldo() {
        entra(CORREO_MECANICO, mecanico);
        ordenDe(mecanico);
        when(ordenRepository.sumaPagos(12L)).thenReturn(new BigDecimal("30.00"));

        OrdenResponse r = service.obtener(12L, CORREO_MECANICO);

        assertThat(r.cliente().nombres()).isEqualTo("Ana");
        assertThat(r.pagado()).isEqualByComparingTo("30.00");
        assertThat(r.saldo()).isEqualByComparingTo("70.00");
    }

    @Test
    void ordenInexistenteDaNoEncontrado() {
        entra(CORREO_MECANICO, mecanico);
        when(ordenRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtener(99L, CORREO_MECANICO)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void elListadoDelMecanicoIgnoraElMecanicoIdPedido() {
        entra(CORREO_MECANICO, mecanico);
        when(ordenRepository.buscar("", "", "", 3L, null, null, PAGINA)).thenReturn(Page.empty());

        service.listar(null, null, 4L, null, null, PAGINA, CORREO_MECANICO);

        verify(ordenRepository).buscar("", "", "", 3L, null, null, PAGINA);
    }

    @Test
    void elListadoNormalizaLosFiltrosYHastaIncluyeTodoElDia() {
        entra(RECEPCION, usuario(2L, "RECEPCIONISTA", true));
        LocalDate dia = LocalDate.of(2026, 12, 1);
        when(ordenRepository.buscar("abc-1", "abc1", "RECIBIDO", 4L, dia.atStartOfDay(),
                dia.plusDays(1).atStartOfDay(), PAGINA)).thenReturn(new PageImpl<>(List.of(nuevaOrden(mecanico))));

        assertThat(service.listar(" ABC-1 ", "recibido", 4L, dia, dia, PAGINA, RECEPCION)).singleElement()
                .satisfies(o -> {
                    assertThat(o.cliente()).isEqualTo("Ana");
                    assertThat(o.placa()).isEqualTo("ABC-123");
                });
    }

    @Test
    void desdePosteriorAHastaEsInvalido() {
        LocalDate dia = LocalDate.of(2026, 12, 1);

        assertThatThrownBy(() -> service.listar(null, null, null, dia.plusDays(1), dia, PAGINA, RECEPCION))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
