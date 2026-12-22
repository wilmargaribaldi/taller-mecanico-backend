package pe.edu.taller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import pe.edu.taller.dto.AnulacionRequest;
import pe.edu.taller.dto.CotizacionRequest;
import pe.edu.taller.dto.CotizacionResponse;
import pe.edu.taller.dto.DiagnosticoRequest;
import pe.edu.taller.dto.EstadoRequest;
import pe.edu.taller.dto.OrdenEdicion;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.dto.RepuestoAgregadoResponse;
import pe.edu.taller.dto.RespuestaCotizacionRequest;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.entity.Cotizacion;
import pe.edu.taller.entity.DetalleRepuesto;
import pe.edu.taller.entity.OrdenServicio;
import pe.edu.taller.entity.Repuesto;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.CotizacionRepository;
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.RepuestoRepository;
import pe.edu.taller.repository.UsuarioRepository;

// Qué se le puede hacer a una orden ya creada. La orden 12 está asignada al mecánico 3.
@ExtendWith(MockitoExtension.class)
class OrdenCicloTest {

    private static final String CORREO = "usuario@taller.pe";

    @Mock
    OrdenServicioRepository ordenRepository;

    @Mock
    UsuarioRepository usuarioRepository;

    @Mock
    CotizacionRepository cotizacionRepository;

    @Mock
    RepuestoRepository repuestoRepository;

    @InjectMocks
    OrdenService service;

    private static Usuario usuario(Long id, String rol) {
        Rol r = mock(Rol.class);
        lenient().when(r.getNombre()).thenReturn(rol);
        Usuario u = new Usuario();
        u.setRol(r);
        u.setNombre("Usuario " + id);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private void entra(Long id, String rol) {
        Usuario u = usuario(id, rol);
        lenient().when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(u));
    }

    private OrdenServicio orden(String estado, String total) {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setCliente(new Cliente());
        OrdenServicio orden = new OrdenServicio();
        orden.setVehiculo(vehiculo);
        orden.setMecanico(usuario(3L, "MECANICO"));
        orden.setEstado(estado);
        orden.setTotal(new BigDecimal(total));
        ReflectionTestUtils.setField(orden, "id", 12L);
        lenient().when(ordenRepository.bloquear(12L)).thenReturn(Optional.of(orden));
        lenient().when(ordenRepository.sumaPagos(12L)).thenReturn(BigDecimal.ZERO);
        return orden;
    }

    private void aprobado(String monto) {
        Cotizacion cotizacion = mock(Cotizacion.class);
        lenient().when(cotizacion.getMonto()).thenReturn(new BigDecimal(monto));
        lenient().when(cotizacionRepository.findFirstByOrdenIdAndEstadoOrderByIdDesc(12L, "APROBADA"))
                .thenReturn(Optional.of(cotizacion));
    }

    private OrdenResponse pasarA(String estado) {
        return service.cambiarEstado(12L, new EstadoRequest(estado, null), CORREO);
    }

    private static void esperaError(HttpStatus status, ThrowingCallable accion) {
        assertThatThrownBy(accion).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(status));
    }

    // ---- Cambiar estado ----

    // Todas las combinaciones de estado actual y estado pedido: solo cuatro son válidas.
    @ParameterizedTest(name = "de {0}")
    @CsvSource({
            "RECIBIDO,DIAGNOSTICO", "DIAGNOSTICO,", "COTIZADO,", "APROBADO,REPARACION", "REPARACION,LISTO",
            "LISTO,ENTREGADO", "ENTREGADO,", "CANCELADO,"})
    void soloSeAvanzaAlEstadoSiguiente(String actual, String unicoValido) {
        entra(1L, "ADMINISTRADOR");
        aprobado("100.00");
        for (String pedido : List.of("DIAGNOSTICO", "REPARACION", "LISTO", "ENTREGADO")) {
            OrdenServicio orden = orden(actual, "100.00");
            if (pedido.equals(unicoValido)) {
                assertThat(pasarA(pedido).estado()).isEqualTo(pedido);
                assertThat(orden.getHistorial()).singleElement()
                        .satisfies(h -> assertThat(h.getEstado()).isEqualTo(pedido));
            } else {
                esperaError(HttpStatus.CONFLICT, () -> pasarA(pedido));
                assertThat(orden.getEstado()).isEqualTo(actual);
                assertThat(orden.getHistorial()).isEmpty();
            }
        }
    }

    @ParameterizedTest(name = "{0} pide {2}")
    @CsvSource({
            "MECANICO,RECIBIDO,DIAGNOSTICO,true", "MECANICO,APROBADO,REPARACION,true",
            "MECANICO,REPARACION,LISTO,true", "MECANICO,LISTO,ENTREGADO,false",
            "RECEPCIONISTA,RECIBIDO,DIAGNOSTICO,false", "RECEPCIONISTA,APROBADO,REPARACION,false",
            "RECEPCIONISTA,REPARACION,LISTO,false", "RECEPCIONISTA,LISTO,ENTREGADO,true"})
    void cadaRolPideSoloSusEstados(String rol, String actual, String pedido, boolean puede) {
        entra(rol.equals("MECANICO") ? 3L : 2L, rol);
        aprobado("100.00");
        orden(actual, "0.00");

        if (puede) {
            assertThat(pasarA(pedido).estado()).isEqualTo(pedido);
        } else {
            esperaError(HttpStatus.FORBIDDEN, () -> pasarA(pedido));
        }
    }

    @Test
    void mecanicoNoCambiaLaOrdenDeOtro() {
        entra(4L, "MECANICO");
        orden("RECIBIDO", "100.00");

        esperaError(HttpStatus.FORBIDDEN, () -> pasarA("DIAGNOSTICO"));
    }

    @Test
    void sinCotizacionAprobadaNoSeRepara() {
        entra(1L, "ADMINISTRADOR");
        orden("APROBADO", "100.00");

        esperaError(HttpStatus.CONFLICT, () -> pasarA("REPARACION"));
    }

    @Test
    void elSobrecostoDeHastaDiezPorCientoSeAcepta() {
        entra(1L, "ADMINISTRADOR");
        aprobado("100.00");
        orden("REPARACION", "110.00");

        assertThat(pasarA("LISTO").estado()).isEqualTo("LISTO");
    }

    @Test
    void elSobrecostoMayorExigeNuevaCotizacion() {
        entra(1L, "ADMINISTRADOR");
        aprobado("100.00");
        orden("REPARACION", "110.01");

        esperaError(HttpStatus.CONFLICT, () -> pasarA("LISTO"));
    }

    @Test
    void conSaldoLaRecepcionistaNoEntrega() {
        entra(2L, "RECEPCIONISTA");
        orden("LISTO", "100.00");

        esperaError(HttpStatus.CONFLICT, () -> pasarA("ENTREGADO"));
    }

    @Test
    void conSaldoElAdministradorSiEntregaYQuedaLaFecha() {
        entra(1L, "ADMINISTRADOR");
        orden("LISTO", "100.00");

        assertThat(pasarA("ENTREGADO").fechaEntrega()).isNotNull();
    }

    @Test
    void pagadaLaRecepcionistaEntrega() {
        entra(2L, "RECEPCIONISTA");
        orden("LISTO", "100.00");
        when(ordenRepository.sumaPagos(12L)).thenReturn(new BigDecimal("100.00"));

        assertThat(pasarA("ENTREGADO").saldo()).isEqualByComparingTo("0");
    }

    // ---- Diagnóstico ----

    @Test
    void elMecanicoAsignadoActualizaSoloLoQueEnvia() {
        entra(3L, "MECANICO");
        orden("DIAGNOSTICO", "100.00").setDiagnostico("Bujías gastadas");

        OrdenResponse r = service.diagnosticar(12L, new DiagnosticoRequest(null, "Cambio de bujías"), CORREO);

        assertThat(r.diagnostico()).isEqualTo("Bujías gastadas");
        assertThat(r.trabajosRealizados()).isEqualTo("Cambio de bujías");
    }

    @Test
    void otroMecanicoNoDiagnostica() {
        entra(4L, "MECANICO");
        orden("DIAGNOSTICO", "100.00");

        esperaError(HttpStatus.FORBIDDEN,
                () -> service.diagnosticar(12L, new DiagnosticoRequest("x", null), CORREO));
    }

    @ParameterizedTest
    @CsvSource({"ENTREGADO", "CANCELADO"})
    void ordenCerradaNoSeDiagnostica(String estado) {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = orden(estado, "100.00");

        esperaError(HttpStatus.CONFLICT,
                () -> service.diagnosticar(12L, new DiagnosticoRequest("x", null), CORREO));
        assertThat(orden.getDiagnostico()).isNull();
    }

    // ---- Editar ----

    private static final LocalDate INGRESO = LocalDate.of(2026, 12, 1);

    private OrdenServicio ordenIngresada(String estado) {
        OrdenServicio orden = orden(estado, "100.00");
        orden.setFechaIngreso(INGRESO.atTime(9, 0));
        return orden;
    }

    private static OrdenEdicion edicion(Long mecanicoId, LocalDate entrega) {
        return new OrdenEdicion("Frenos que rechinan", "URGENTE", mecanicoId, entrega);
    }

    @Test
    void editaAunqueSuMecanicoYaNoEsteActivo() {
        OrdenServicio orden = ordenIngresada("REPARACION");
        orden.getMecanico().setActivo(false);

        OrdenResponse r = service.editar(12L, edicion(3L, INGRESO));

        assertThat(r.fallaReportada()).isEqualTo("Frenos que rechinan");
        assertThat(r.prioridad()).isEqualTo("URGENTE");
        assertThat(r.fechaEntregaEst()).isEqualTo(INGRESO);
    }

    @Test
    void elMecanicoNuevoDebeEstarActivo() {
        ordenIngresada("RECIBIDO");
        Usuario otro = usuario(4L, "MECANICO");
        otro.setActivo(false);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(otro));

        esperaError(HttpStatus.BAD_REQUEST, () -> service.editar(12L, edicion(4L, INGRESO)));
    }

    @Test
    void cambiaDeMecanico() {
        ordenIngresada("RECIBIDO");
        Usuario otro = usuario(4L, "MECANICO");
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(otro));

        assertThat(service.editar(12L, edicion(4L, INGRESO)).mecanico().id()).isEqualTo(4L);
    }

    @Test
    void entregaEstimadaAnteriorAlIngresoEsInvalida() {
        ordenIngresada("RECIBIDO");

        esperaError(HttpStatus.BAD_REQUEST, () -> service.editar(12L, edicion(3L, INGRESO.minusDays(1))));
    }

    @ParameterizedTest
    @CsvSource({"ENTREGADO", "CANCELADO"})
    void ordenCerradaNoSeEdita(String estado) {
        OrdenServicio orden = ordenIngresada(estado);

        esperaError(HttpStatus.CONFLICT, () -> service.editar(12L, edicion(3L, INGRESO)));
        assertThat(orden.getFallaReportada()).isNull();
    }

    // ---- Repuestos de la orden ----

    // Repuesto 5, de 20.00 la unidad.
    private static Repuesto repuesto() {
        Repuesto r = new Repuesto();
        r.setNombre("Filtro");
        r.setPrecioVenta(new BigDecimal("20.00"));
        ReflectionTestUtils.setField(r, "id", 5L);
        return r;
    }

    // Una orden de 100.00 con el detalle 7: 2 unidades a 15.00.
    private OrdenServicio ordenConRepuesto(String estado) {
        OrdenServicio orden = orden(estado, "100.00");
        DetalleRepuesto detalle = new DetalleRepuesto(orden, repuesto(), 2, new BigDecimal("15.00"));
        ReflectionTestUtils.setField(detalle, "id", 7L);
        orden.getRepuestos().add(detalle);
        return orden;
    }

    private RepuestoAgregadoResponse agregarTres() {
        return service.agregarRepuesto(12L, new OrdenRequest.Repuesto(5L, 3), CORREO);
    }

    @Test
    void agregarDescuentaStockYSumaAlTotal() {
        entra(3L, "MECANICO");
        OrdenServicio orden = orden("REPARACION", "100.00");
        when(repuestoRepository.findById(5L)).thenReturn(Optional.of(repuesto()));
        when(repuestoRepository.descontarStock(5L, 3)).thenReturn(1);

        RepuestoAgregadoResponse r = agregarTres();

        assertThat(r.total()).isEqualByComparingTo("160.00");
        assertThat(r.detalle().precioUnitario()).isEqualByComparingTo("20.00");
        assertThat(orden.getRepuestos()).hasSize(1);
    }

    @Test
    void sinStockNoSeAgrega() {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = orden("REPARACION", "100.00");
        when(repuestoRepository.findById(5L)).thenReturn(Optional.of(repuesto()));
        when(repuestoRepository.descontarStock(5L, 3)).thenReturn(0);

        esperaError(HttpStatus.CONFLICT, this::agregarTres);
        assertThat(orden.getTotal()).isEqualByComparingTo("100.00");
        assertThat(orden.getRepuestos()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"LISTO", "ENTREGADO", "CANCELADO"})
    void noSeAgregaEnListaNiCerrada(String estado) {
        entra(1L, "ADMINISTRADOR");
        orden(estado, "100.00");

        esperaError(HttpStatus.CONFLICT, this::agregarTres);
        verifyNoInteractions(repuestoRepository);
    }

    @Test
    void otroMecanicoNoTocaLosRepuestos() {
        entra(4L, "MECANICO");
        ordenConRepuesto("REPARACION");

        esperaError(HttpStatus.FORBIDDEN, this::agregarTres);
        esperaError(HttpStatus.FORBIDDEN, () -> service.quitarRepuesto(12L, 7L, CORREO));
        verifyNoInteractions(repuestoRepository);
    }

    @ParameterizedTest
    @CsvSource({"REPARACION", "LISTO"})
    void quitarDevuelveStockYRestaDelTotal(String estado) {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = ordenConRepuesto(estado);

        service.quitarRepuesto(12L, 7L, CORREO);

        assertThat(orden.getTotal()).isEqualByComparingTo("70.00");
        assertThat(orden.getRepuestos()).isEmpty();
        verify(repuestoRepository).devolverStock(5L, 2);
    }

    @Test
    void elDetalleDebeSerDeEsaOrden() {
        entra(1L, "ADMINISTRADOR");
        ordenConRepuesto("REPARACION");

        esperaError(HttpStatus.NOT_FOUND, () -> service.quitarRepuesto(12L, 8L, CORREO));
        verify(repuestoRepository, never()).devolverStock(5L, 2);
    }

    @ParameterizedTest
    @CsvSource({"ENTREGADO", "CANCELADO"})
    void ordenCerradaNoDevuelveRepuestos(String estado) {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = ordenConRepuesto(estado);

        esperaError(HttpStatus.CONFLICT, () -> service.quitarRepuesto(12L, 7L, CORREO));
        assertThat(orden.getRepuestos()).hasSize(1);
        verifyNoInteractions(repuestoRepository);
    }

    // ---- Anular ----

    private OrdenResponse anular() {
        return service.anular(12L, new AnulacionRequest("El cliente desistió"), CORREO);
    }

    @ParameterizedTest
    @CsvSource({"RECIBIDO", "COTIZADO", "REPARACION", "LISTO"})
    void anularDevuelveElStockYConservaElDetalle(String estado) {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = ordenConRepuesto(estado);

        assertThat(anular().estado()).isEqualTo("CANCELADO");
        verify(repuestoRepository).devolverStock(5L, 2);
        assertThat(orden.getRepuestos()).hasSize(1);
        assertThat(orden.getHistorial()).singleElement()
                .satisfies(h -> assertThat(h.getComentario()).isEqualTo("El cliente desistió"));
    }

    // CANCELADO cubre la doble anulación: el stock no se devuelve dos veces.
    @ParameterizedTest
    @CsvSource({"ENTREGADO", "CANCELADO"})
    void ordenCerradaNoSeAnula(String estado) {
        entra(1L, "ADMINISTRADOR");
        ordenConRepuesto(estado);

        esperaError(HttpStatus.CONFLICT, this::anular);
        verifyNoInteractions(repuestoRepository);
    }

    // ---- Cotizar ----

    private CotizacionResponse cotizar() {
        return service.cotizar(12L, new CotizacionRequest(new BigDecimal("150.00")), CORREO);
    }

    private void guardaCotizaciones() {
        lenient().when(cotizacionRepository.save(any(Cotizacion.class))).thenAnswer(i -> i.getArgument(0));
    }

    // Con el total dentro del 10 % de lo aprobado, solo se cotiza desde DIAGNOSTICO y COTIZADO.
    @ParameterizedTest(name = "en {0}")
    @CsvSource({
            "RECIBIDO,false", "DIAGNOSTICO,true", "COTIZADO,true", "APROBADO,false", "REPARACION,false",
            "LISTO,false", "ENTREGADO,false", "CANCELADO,false"})
    void seCotizaSoloEnLosEstadosQueLoAdmiten(String estado, boolean puede) {
        entra(2L, "RECEPCIONISTA");
        aprobado("100.00");
        guardaCotizaciones();
        OrdenServicio orden = orden(estado, "110.00");
        orden.setDiagnostico("Bujías gastadas");

        if (puede) {
            CotizacionResponse r = cotizar();
            assertThat(r.estado()).isEqualTo("PENDIENTE");
            assertThat(r.monto()).isEqualByComparingTo("150.00");
            assertThat(orden.getEstado()).isEqualTo("COTIZADO");
            assertThat(orden.getHistorial()).singleElement()
                    .satisfies(h -> assertThat(h.getEstado()).isEqualTo("COTIZADO"));
        } else {
            esperaError(HttpStatus.CONFLICT, this::cotizar);
            assertThat(orden.getEstado()).isEqualTo(estado);
            verify(cotizacionRepository, never()).save(any(Cotizacion.class));
        }
    }

    @ParameterizedTest(name = "en {0}")
    @CsvSource({"APROBADO", "REPARACION"})
    void elSobrecostoPermiteVolverACotizar(String estado) {
        entra(1L, "ADMINISTRADOR");
        aprobado("100.00");
        guardaCotizaciones();
        OrdenServicio orden = orden(estado, "110.01");

        cotizar();

        assertThat(orden.getEstado()).isEqualTo("COTIZADO");
    }

    @Test
    void sinDiagnosticoNoSeCotiza() {
        entra(1L, "ADMINISTRADOR");
        orden("DIAGNOSTICO", "100.00");

        esperaError(HttpStatus.CONFLICT, this::cotizar);
    }

    @Test
    void soloHayUnaCotizacionPendiente() {
        entra(1L, "ADMINISTRADOR");
        orden("COTIZADO", "100.00");
        when(cotizacionRepository.findFirstByOrdenIdAndEstadoOrderByIdDesc(12L, "PENDIENTE"))
                .thenReturn(Optional.of(mock(Cotizacion.class)));

        esperaError(HttpStatus.CONFLICT, this::cotizar);
        verify(cotizacionRepository, never()).save(any(Cotizacion.class));
    }

    @Test
    void listarCotizacionesDeUnaOrdenInexistenteDaNoEncontrado() {
        esperaError(HttpStatus.NOT_FOUND, () -> service.listarCotizaciones(99L, Pageable.unpaged()));
    }

    // ---- Aprobar o rechazar ----

    // La cotización 8, pendiente, de la orden 12.
    private Cotizacion pendiente(OrdenServicio orden) {
        Cotizacion cotizacion = new Cotizacion(orden, new BigDecimal("150.00"), INGRESO.atTime(10, 0));
        ReflectionTestUtils.setField(cotizacion, "id", 8L);
        lenient().when(cotizacionRepository.bloquear(8L)).thenReturn(Optional.of(cotizacion));
        return cotizacion;
    }

    private CotizacionResponse responder(String estado) {
        return service.responderCotizacion(8L, new RespuestaCotizacionRequest(estado, "WHATSAPP"), CORREO);
    }

    @Test
    void aprobarDejaLaOrdenAprobadaYRegistraQuienYComo() {
        entra(2L, "RECEPCIONISTA");
        OrdenServicio orden = orden("COTIZADO", "100.00");
        pendiente(orden);

        CotizacionResponse r = responder("APROBADA");

        assertThat(r.estado()).isEqualTo("APROBADA");
        assertThat(r.medio()).isEqualTo("WHATSAPP");
        assertThat(r.usuario()).isEqualTo("Usuario 2");
        assertThat(r.fechaRespuesta()).isNotNull();
        assertThat(orden.getEstado()).isEqualTo("APROBADO");
        assertThat(orden.getHistorial()).singleElement()
                .satisfies(h -> assertThat(h.getEstado()).isEqualTo("APROBADO"));
    }

    @Test
    void rechazarDejaLaOrdenEnCotizado() {
        entra(1L, "ADMINISTRADOR");
        OrdenServicio orden = orden("COTIZADO", "100.00");
        pendiente(orden);

        assertThat(responder("RECHAZADA").estado()).isEqualTo("RECHAZADA");
        assertThat(orden.getEstado()).isEqualTo("COTIZADO");
        assertThat(orden.getHistorial()).isEmpty();
    }

    @Test
    void rechazarElSobrecostoVuelveALoAprobadoPeroSigueBloqueandoListo() {
        entra(1L, "ADMINISTRADOR");
        aprobado("100.00");
        OrdenServicio orden = orden("COTIZADO", "130.00");
        pendiente(orden);

        responder("RECHAZADA");

        assertThat(orden.getEstado()).isEqualTo("APROBADO");
        assertThat(orden.getHistorial()).singleElement()
                .satisfies(h -> assertThat(h.getComentario()).contains("rechazada"));
        pasarA("REPARACION");
        esperaError(HttpStatus.CONFLICT, () -> pasarA("LISTO"));
    }

    @ParameterizedTest
    @CsvSource({"APROBADA", "RECHAZADA"})
    void noSeRespondeDosVeces(String anterior) {
        OrdenServicio orden = orden("COTIZADO", "100.00");
        pendiente(orden).responder(anterior, "CORREO", usuario(1L, "ADMINISTRADOR"), INGRESO.atTime(11, 0));

        esperaError(HttpStatus.CONFLICT, () -> responder("APROBADA"));
        assertThat(orden.getEstado()).isEqualTo("COTIZADO");
    }

    @Test
    void enUnaOrdenAnuladaNoSeResponde() {
        OrdenServicio orden = orden("CANCELADO", "100.00");
        Cotizacion cotizacion = pendiente(orden);

        esperaError(HttpStatus.CONFLICT, () -> responder("APROBADA"));
        assertThat(cotizacion.getEstado()).isEqualTo("PENDIENTE");
    }

    @Test
    void cotizacionInexistenteDaNoEncontrado() {
        esperaError(HttpStatus.NOT_FOUND, () -> responder("APROBADA"));
    }

    @Test
    void ordenInexistenteDaNoEncontrado() {
        when(ordenRepository.bloquear(99L)).thenReturn(Optional.empty());

        esperaError(HttpStatus.NOT_FOUND, () -> service.editar(99L, edicion(3L, INGRESO)));
    }
}
