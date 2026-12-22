package pe.edu.taller.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.OrdenListadoResponse;
import pe.edu.taller.dto.OrdenRequest;
import pe.edu.taller.dto.OrdenResponse;
import pe.edu.taller.dto.OrdenResumenResponse;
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
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.RepuestoRepository;
import pe.edu.taller.repository.ServicioRepository;
import pe.edu.taller.repository.UsuarioRepository;
import pe.edu.taller.repository.VehiculoRepository;

@Service
public class OrdenService {

    private final OrdenServicioRepository ordenRepository;
    private final ClienteRepository clienteRepository;
    private final VehiculoRepository vehiculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final RepuestoRepository repuestoRepository;

    public OrdenService(OrdenServicioRepository ordenRepository, ClienteRepository clienteRepository,
            VehiculoRepository vehiculoRepository, UsuarioRepository usuarioRepository,
            ServicioRepository servicioRepository, RepuestoRepository repuestoRepository) {
        this.ordenRepository = ordenRepository;
        this.clienteRepository = clienteRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.repuestoRepository = repuestoRepository;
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
        OrdenServicio orden = ordenRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe la orden con id " + id));
        if (esMecanico(usuario) && !orden.getMecanico().getId().equals(usuario.getId())) {
            throw ApiException.prohibido("Solo puede ver las órdenes que tiene asignadas");
        }
        return aResponse(orden, ordenRepository.sumaPagos(id));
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
                o.getRepuestos().stream()
                        .map(d -> new OrdenResponse.Repuesto(d.getId(), d.getRepuesto().getId(),
                                d.getRepuesto().getCodigo(), d.getRepuesto().getNombre(), d.getCantidad(),
                                d.getPrecioUnitario()))
                        .toList(),
                o.getTotal(), pagado, o.getTotal().subtract(pagado));
    }
}
