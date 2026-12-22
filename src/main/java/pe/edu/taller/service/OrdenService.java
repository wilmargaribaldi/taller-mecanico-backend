package pe.edu.taller.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.AnulacionRequest;
import pe.edu.taller.dto.CotizacionRequest;
import pe.edu.taller.dto.CotizacionResponse;
import pe.edu.taller.dto.DiagnosticoRequest;
import pe.edu.taller.dto.EstadoRequest;
import pe.edu.taller.dto.HistorialResponse;
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.OrdenEdicion;
import pe.edu.taller.dto.OrdenListadoResponse;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.dto.RepuestoAgregadoResponse;
import pe.edu.taller.dto.RespuestaCotizacionRequest;
import pe.edu.taller.entity.Cotizacion;
import pe.edu.taller.entity.DetalleRepuesto;
import pe.edu.taller.entity.DetalleServicio;
import pe.edu.taller.entity.HistorialEstado;
import pe.edu.taller.entity.OrdenServicio;
import pe.edu.taller.entity.Repuesto;
import pe.edu.taller.entity.Servicio;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.CotizacionRepository;
import pe.edu.taller.repository.HistorialEstadoRepository;
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.RepuestoRepository;
import pe.edu.taller.repository.ServicioRepository;
import pe.edu.taller.repository.UsuarioRepository;
import pe.edu.taller.repository.VehiculoRepository;

@Service
public class OrdenService {

    // A cada estado que se pide por PATCH solo se llega desde el anterior: no se saltan etapas.
    private static final Map<String, String> ESTADO_PREVIO = Map.of(
            "DIAGNOSTICO", "RECIBIDO", "REPARACION", "APROBADO", "LISTO", "REPARACION", "ENTREGADO", "LISTO");
    // El total puede superar hasta en 10 % lo aprobado sin pedir una nueva cotización.
    private static final BigDecimal TOLERANCIA = new BigDecimal("1.10");

    private final OrdenServicioRepository ordenRepository;
    private final ClienteRepository clienteRepository;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final RepuestoRepository repuestoRepository;
    private final HistorialEstadoRepository historialRepository;
    private final CotizacionRepository cotizacionRepository;

    public OrdenService(OrdenServicioRepository ordenRepository, ClienteRepository clienteRepository,
            VehiculoRepository vehiculoRepository, UsuarioRepository usuarioRepository,
            ServicioRepository servicioRepository, RepuestoRepository repuestoRepository,
            HistorialEstadoRepository historialRepository, CotizacionRepository cotizacionRepository) {
        this.ordenRepository = ordenRepository;
        this.clienteRepository = clienteRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.repuestoRepository = repuestoRepository;
        this.historialRepository = historialRepository;
        this.cotizacionRepository = cotizacionRepository;
    }

    @Transactional(readOnly = true)
    public Page<OrdenResumenResponse> listarPorCliente(Long clienteId, Pageable pageable) {
        if (!clienteRepository.existsById(clienteId)) {
            throw ApiException.noEncontrado("No existe el cliente con id " + clienteId);
        }
        return ordenRepository.findByVehiculoClienteId(clienteId, pageable)
                .map(o -> new OrdenResumenResponse(o.getId(), o.getCodigo(), o.getVehiculo().getPlaca(),
                        o.getFechaIngreso(), o.getEstado()));
    }

    @Transactional(readOnly = true)
    public Page<OrdenListadoResponse> listar(String buscar, String estado, Long mecanicoId, LocalDate desde,
            LocalDate hasta, Pageable pageable, String correo) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw ApiException.invalido("La fecha desde no puede ser posterior a la fecha hasta");
        }
        Usuario usuario = usuarioActual(correo);
        // El Mecánico solo ve las suyas, pida lo que pida.
        Long mecanico = esMecanico(usuario) ? usuario.getId() : mecanicoId;
        String texto = buscar == null ? "" : buscar.trim().toLowerCase(Locale.ROOT);
        return ordenRepository.buscar(texto, texto.replaceAll("[\\s-]", ""),
                        estado == null ? "" : estado.trim().toUpperCase(Locale.ROOT), mecanico,
                        desde == null ? null : desde.atStartOfDay(),
                        hasta == null ? null : hasta.plusDays(1).atStartOfDay(), pageable)
                .map(o -> new OrdenListadoResponse(o.getId(), o.getCodigo(), o.getVehiculo().getCliente().getNombres(),
                        o.getVehiculo().getPlaca(), o.getMecanico().getNombre(), o.getEstado(),
                        o.getFechaIngreso(), o.getTotal()));
    }

    @Transactional(readOnly = true)
    public OrdenResponse obtener(Long id, String correo) {
        Usuario usuario = usuarioActual(correo);
        OrdenServicio orden = ordenRepository.findById(id).orElseThrow(() -> ordenNoExiste(id));
        exigirAsignada(orden, usuario);
        return aResponse(orden, ordenRepository.sumaPagos(id));
    }

    @Transactional(readOnly = true)
    public Page<HistorialResponse> historial(Long id, Pageable pageable, String correo) {
        Usuario usuario = usuarioActual(correo);
        exigirAsignada(ordenRepository.findById(id).orElseThrow(() -> ordenNoExiste(id)), usuario);
        return historialRepository.findByOrdenId(id, pageable)
                .map(h -> new HistorialResponse(h.getFecha(), h.getEstado(), h.getUsuario().getNombre(),
                        h.getComentario()));
    }

    @Transactional
    public OrdenResponse cambiarEstado(Long id, EstadoRequest request, String correo) {
        OrdenServicio orden = bloquear(id);
        Usuario usuario = usuarioActual(correo);
        exigirAsignada(orden, usuario);
        String nuevo = request.estado();
        String rol = usuario.getRol().getNombre();
        boolean permitido = switch (rol) {
            case "ADMINISTRADOR" -> true;
            case "MECANICO" -> !nuevo.equals("ENTREGADO");
            case "RECEPCIONISTA" -> nuevo.equals("ENTREGADO");
            default -> false;
        };
        if (!permitido) {
            throw ApiException.prohibido("Su rol no puede pasar una orden a " + nuevo);
        }
        exigirAbierta(orden);
        if (!orden.getEstado().equals(ESTADO_PREVIO.get(nuevo))) {
            throw ApiException.conflicto("No se puede pasar de " + orden.getEstado() + " a " + nuevo);
        }

        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        BigDecimal pagado = ordenRepository.sumaPagos(id);
        if (nuevo.equals("REPARACION")) {
            montoAprobado(id);
        } else if (nuevo.equals("LISTO")) {
            BigDecimal aprobado = montoAprobado(id);
            if (haySobrecosto(orden, aprobado)) {
                throw ApiException.conflicto("El total supera en más de 10 % lo aprobado (" + aprobado
                        + "): se necesita una nueva cotización");
            }
        } else if (nuevo.equals("ENTREGADO")) {
            if (orden.getTotal().compareTo(pagado) > 0 && !rol.equals("ADMINISTRADOR")) {
                throw ApiException.conflicto("La orden tiene saldo pendiente: solo el Administrador puede entregarla");
            }
            orden.setFechaEntrega(ahora);
        }
        orden.setEstado(nuevo);
        orden.getHistorial().add(new HistorialEstado(orden, usuario, nuevo, ahora, request.comentario()));
        return aResponse(orden, pagado);
    }

    // Todo en una transacción: si algo falla, también se devuelve el stock ya descontado.
    @Transactional
    public OrdenResponse crear(OrdenRequest request, String correo) {
        Usuario usuario = usuarioActual(correo);
        Vehiculo vehiculo = vehiculoRepository.findById(request.vehiculoId())
                .orElseThrow(() -> ApiException.noEncontrado("No existe el vehículo con id " + request.vehiculoId()));
        Usuario mecanico = mecanicoActivo(request.mecanicoId());

        Integer ultimoKm = ordenRepository.kilometrajeMaximo(vehiculo.getId());
        if (ultimoKm != null && request.kilometraje() < ultimoKm) {
            throw ApiException.invalido("El kilometraje no puede ser menor al último registrado (" + ultimoKm + ")");
        }

        OrdenServicio orden = new OrdenServicio();
        // La columna es obligatoria y única, y el código sale del id: primero uno temporal.
        orden.setCodigo("TMP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 11));
        orden.setVehiculo(vehiculo);
        orden.setMecanico(mecanico);
        orden.setFechaIngreso(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        orden.setKilometraje(request.kilometraje());
        orden.setFallaReportada(request.fallaReportada());
        orden.setPrioridad(request.prioridad());
        orden.setFechaEntregaEst(request.fechaEntregaEst());
        orden.setEstado("RECIBIDO");

        BigDecimal total = BigDecimal.ZERO;
        for (OrdenRequest.Servicio linea : request.servicios()) {
            Servicio servicio = servicioActivo(linea.servicioId());
            int cantidad = Objects.requireNonNullElse(linea.cantidad(), 1);
            orden.getServicios().add(new DetalleServicio(orden, servicio, cantidad, servicio.getPrecioBase()));
            total = total.add(servicio.getPrecioBase().multiply(BigDecimal.valueOf(cantidad)));
        }
        // En orden de id: dos órdenes simultáneas bloquean los repuestos en la misma secuencia (sin interbloqueos).
        // El stock se descuenta antes de guardar la orden, por la misma razón.
        List<OrdenRequest.Repuesto> lineas = request.repuestos() == null ? List.of() : request.repuestos().stream()
                .sorted(Comparator.comparing(OrdenRequest.Repuesto::repuestoId))
                .toList();
        for (OrdenRequest.Repuesto linea : lineas) {
            Repuesto repuesto = descontarStock(linea.repuestoId(), linea.cantidad());
            orden.getRepuestos().add(
                    new DetalleRepuesto(orden, repuesto, linea.cantidad(), repuesto.getPrecioVenta()));
            total = total.add(repuesto.getPrecioVenta().multiply(BigDecimal.valueOf(linea.cantidad())));
        }
        orden.setTotal(total);
        orden.getHistorial().add(
                new HistorialEstado(orden, usuario, orden.getEstado(), orden.getFechaIngreso(), null));

        ordenRepository.save(orden);
        orden.setCodigo("OS-%06d".formatted(orden.getId()));
        // Una orden nueva no tiene pagos.
        return aResponse(orden, BigDecimal.ZERO);
    }

    // Para modificar una orden. Debe ser la primera lectura de la transacción: así lo que se lea después
    // incluye lo que confirmó quien tenía antes el bloqueo.
    private OrdenServicio bloquear(Long id) {
        return ordenRepository.bloquear(id).orElseThrow(() -> ordenNoExiste(id));
    }

    private static ApiException ordenNoExiste(Long id) {
        return ApiException.noEncontrado("No existe la orden con id " + id);
    }

    private static void exigirAsignada(OrdenServicio orden, Usuario usuario) {
        if (esMecanico(usuario) && !orden.getMecanico().getId().equals(usuario.getId())) {
            throw ApiException.prohibido("La orden está asignada a otro mecánico");
        }
    }

    private static void exigirAbierta(OrdenServicio orden) {
        if (orden.getEstado().equals("ENTREGADO") || orden.getEstado().equals("CANCELADO")) {
            throw ApiException.conflicto("Una orden en estado " + orden.getEstado() + " no se puede modificar");
        }
    }

    private static boolean haySobrecosto(OrdenServicio orden, BigDecimal aprobado) {
        return orden.getTotal().compareTo(aprobado.multiply(TOLERANCIA)) > 0;
    }

    private BigDecimal montoAprobado(Long ordenId) {
        return cotizacionRepository.findFirstByOrdenIdAndEstadoOrderByIdDesc(ordenId, "APROBADA")
                .map(Cotizacion::getMonto)
                .orElseThrow(() -> ApiException.conflicto("La orden no tiene una cotización aprobada"));
    }

    @Transactional
    public OrdenResponse editar(Long id, OrdenEdicion request) {
        OrdenServicio orden = bloquear(id);
        exigirAbierta(orden);
        if (request.fechaEntregaEst().isBefore(orden.getFechaIngreso().toLocalDate())) {
            throw ApiException.invalido("La entrega estimada no puede ser anterior al ingreso");
        }
        // Solo se valida al cambiarlo: desactivar un mecánico no impide editar sus órdenes.
        if (!orden.getMecanico().getId().equals(request.mecanicoId())) {
            orden.setMecanico(mecanicoActivo(request.mecanicoId()));
        }
        orden.setFallaReportada(request.fallaReportada());
        orden.setPrioridad(request.prioridad());
        orden.setFechaEntregaEst(request.fechaEntregaEst());
        return aResponse(orden, ordenRepository.sumaPagos(id));
    }

    // La Recepcionista no llega aquí (ver SecurityConfig).
    @Transactional
    public OrdenResponse diagnosticar(Long id, DiagnosticoRequest request, String correo) {
        OrdenServicio orden = bloquear(id);
        exigirAsignada(orden, usuarioActual(correo));
        exigirAbierta(orden);
        if (request.diagnostico() != null) {
            orden.setDiagnostico(request.diagnostico());
        }
        if (request.trabajosRealizados() != null) {
            orden.setTrabajosRealizados(request.trabajosRealizados());
        }
        return aResponse(orden, ordenRepository.sumaPagos(id));
    }

    @Transactional
    public RepuestoAgregadoResponse agregarRepuesto(Long id, OrdenRequest.Repuesto request, String correo) {
        OrdenServicio orden = bloquear(id);
        exigirAsignada(orden, usuarioActual(correo));
        exigirAbierta(orden);
        // En LISTO el control del 10 % ya pasó: agregar ahora lo saltaría.
        if (orden.getEstado().equals("LISTO")) {
            throw ApiException.conflicto("No se agregan repuestos a una orden en estado LISTO");
        }
        Repuesto repuesto = descontarStock(request.repuestoId(), request.cantidad());
        DetalleRepuesto detalle = new DetalleRepuesto(orden, repuesto, request.cantidad(), repuesto.getPrecioVenta());
        orden.getRepuestos().add(detalle);
        orden.setTotal(orden.getTotal().add(importe(detalle)));
        // El detalle recibe su id al escribirse en la BD.
        ordenRepository.flush();
        return new RepuestoAgregadoResponse(aResponse(detalle), orden.getTotal());
    }

    @Transactional
    public void quitarRepuesto(Long id, Long detalleId, String correo) {
        OrdenServicio orden = bloquear(id);
        exigirAsignada(orden, usuarioActual(correo));
        exigirAbierta(orden);
        DetalleRepuesto detalle = orden.getRepuestos().stream()
                .filter(d -> d.getId().equals(detalleId))
                .findFirst()
                .orElseThrow(() -> ApiException.noEncontrado("La orden no tiene el detalle con id " + detalleId));
        orden.getRepuestos().remove(detalle);
        orden.setTotal(orden.getTotal().subtract(importe(detalle)));
        repuestoRepository.devolverStock(detalle.getRepuesto().getId(), detalle.getCantidad());
    }

    // Solo el Administrador llega aquí (ver SecurityConfig). Los detalles se conservan como registro.
    @Transactional
    public OrdenResponse anular(Long id, AnulacionRequest request, String correo) {
        OrdenServicio orden = bloquear(id);
        exigirAbierta(orden);
        Usuario usuario = usuarioActual(correo);
        // En orden de id, igual que al crear: evita interbloqueos.
        orden.getRepuestos().stream()
                .sorted(Comparator.comparing((DetalleRepuesto d) -> d.getRepuesto().getId()))
                .forEach(d -> repuestoRepository.devolverStock(d.getRepuesto().getId(), d.getCantidad()));
        orden.setEstado("CANCELADO");
        orden.getHistorial().add(new HistorialEstado(orden, usuario, orden.getEstado(),
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), request.comentario()));
        return aResponse(orden, ordenRepository.sumaPagos(id));
    }

    // Solo Administrador y Recepcionista llegan a las cotizaciones (ver SecurityConfig).
    @Transactional(readOnly = true)
    public Page<CotizacionResponse> listarCotizaciones(Long id, Pageable pageable) {
        if (!ordenRepository.existsById(id)) {
            throw ordenNoExiste(id);
        }
        return cotizacionRepository.findByOrdenId(id, pageable).map(OrdenService::aResponse);
    }

    @Transactional
    public CotizacionResponse cotizar(Long id, CotizacionRequest request, String correo) {
        OrdenServicio orden = bloquear(id);
        exigirAbierta(orden);
        if (cotizacionRepository.findFirstByOrdenIdAndEstadoOrderByIdDesc(id, "PENDIENTE").isPresent()) {
            throw ApiException.conflicto("La orden ya tiene una cotización pendiente de respuesta");
        }
        switch (orden.getEstado()) {
            case "DIAGNOSTICO" -> {
                if (orden.getDiagnostico() == null) {
                    throw ApiException.conflicto("Registre el diagnóstico antes de cotizar");
                }
            }
            // Sin pendiente, una orden en COTIZADO es porque se rechazó la anterior.
            case "COTIZADO" -> { }
            case "APROBADO", "REPARACION" -> {
                if (!haySobrecosto(orden, montoAprobado(id))) {
                    throw ApiException.conflicto(
                            "Solo se vuelve a cotizar si el total supera en más de 10 % lo aprobado");
                }
            }
            default -> throw ApiException.conflicto("No se cotiza una orden en estado " + orden.getEstado());
        }

        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        orden.setEstado("COTIZADO");
        orden.getHistorial().add(new HistorialEstado(orden, usuarioActual(correo), orden.getEstado(), ahora, null));
        return aResponse(cotizacionRepository.save(new Cotizacion(orden, request.monto(), ahora)));
    }

    @Transactional
    public CotizacionResponse responderCotizacion(Long cotizacionId, RespuestaCotizacionRequest request,
            String correo) {
        // Primero los dos bloqueos, sin otras lecturas antes: dos respuestas a la vez no pasan ambas.
        Cotizacion cotizacion = cotizacionRepository.bloquear(cotizacionId).orElseThrow(
                () -> ApiException.noEncontrado("No existe la cotización con id " + cotizacionId));
        OrdenServicio orden = bloquear(cotizacion.getOrden().getId());
        exigirAbierta(orden);
        if (!cotizacion.getEstado().equals("PENDIENTE")) {
            throw ApiException.conflicto("La cotización ya fue respondida: " + cotizacion.getEstado());
        }

        Usuario usuario = usuarioActual(correo);
        LocalDateTime ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        cotizacion.responder(request.estado(), request.medio(), usuario, ahora);
        // Si se rechaza una nueva cotización (por sobrecosto), la aprobada antes sigue vigente. Si no había
        // ninguna, la orden sigue en COTIZADO y admite otra.
        boolean aprueba = request.estado().equals("APROBADA");
        if (aprueba || cotizacionRepository
                .findFirstByOrdenIdAndEstadoOrderByIdDesc(orden.getId(), "APROBADA").isPresent()) {
            orden.setEstado("APROBADO");
            orden.getHistorial().add(new HistorialEstado(orden, usuario, orden.getEstado(), ahora,
                    aprueba ? null : "Nueva cotización rechazada: sigue vigente la anterior"));
        }
        return aResponse(cotizacion);
    }

    private static CotizacionResponse aResponse(Cotizacion c) {
        return new CotizacionResponse(c.getId(), c.getOrden().getId(), c.getMonto(), c.getEstado(),
                c.getFechaEmision(), c.getFechaRespuesta(), c.getMedioRespuesta(),
                c.getUsuario() == null ? null : c.getUsuario().getNombre());
    }

    private static BigDecimal importe(DetalleRepuesto detalle) {
        return detalle.getPrecioUnitario().multiply(BigDecimal.valueOf(detalle.getCantidad()));
    }

    private Usuario usuarioActual(String correo) {
        return usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> ApiException.noAutorizado("Sesión no válida"));
    }

    private static boolean esMecanico(Usuario usuario) {
        return usuario.getRol().getNombre().equals("MECANICO");
    }

    private Usuario mecanicoActivo(Long id) {
        Usuario mecanico = usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el usuario con id " + id));
        if (!mecanico.getActivo() || !esMecanico(mecanico)) {
            throw ApiException.invalido("El usuario " + mecanico.getNombre() + " no es un mecánico activo");
        }
        return mecanico;
    }

    private Servicio servicioActivo(Integer id) {
        Servicio servicio = servicioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el servicio con id " + id));
        if (!servicio.getActivo()) {
            throw ApiException.invalido("El servicio " + servicio.getNombre() + " está desactivado");
        }
        return servicio;
    }

    private Repuesto descontarStock(Long id, int cantidad) {
        Repuesto repuesto = repuestoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el repuesto con id " + id));
        if (!repuesto.getActivo()) {
            throw ApiException.invalido("El repuesto " + repuesto.getNombre() + " está desactivado");
        }
        if (repuestoRepository.descontarStock(id, cantidad) == 0) {
            throw ApiException.conflicto("Stock insuficiente del repuesto " + repuesto.getNombre());
        }
        return repuesto;
    }

    private OrdenResponse aResponse(OrdenServicio o, BigDecimal pagado) {
        Vehiculo vehiculo = o.getVehiculo();
        return new OrdenResponse(o.getId(), o.getCodigo(), o.getEstado(), o.getPrioridad(), o.getFechaIngreso(),
                o.getFechaEntregaEst(), o.getFechaEntrega(), o.getKilometraje(), o.getFallaReportada(),
                o.getDiagnostico(), o.getTrabajosRealizados(),
                ClienteService.aResponse(vehiculo.getCliente()),
                VehiculoService.aResponse(vehiculo),
                new MecanicoResponse(o.getMecanico().getId(), o.getMecanico().getNombre()),
                o.getServicios().stream()
                        .map(d -> new OrdenResponse.Servicio(d.getId(), d.getServicio().getId(),
                                d.getServicio().getNombre(), d.getCantidad(), d.getPrecio()))
                        .toList(),
                o.getRepuestos().stream().map(OrdenService::aResponse).toList(),
                o.getTotal(), pagado, o.getTotal().subtract(pagado));
    }

    private static OrdenResponse.Repuesto aResponse(DetalleRepuesto d) {
        return new OrdenResponse.Repuesto(d.getId(), d.getRepuesto().getId(), d.getRepuesto().getCodigo(),
                d.getRepuesto().getNombre(), d.getCantidad(), d.getPrecioUnitario());
    }
}
