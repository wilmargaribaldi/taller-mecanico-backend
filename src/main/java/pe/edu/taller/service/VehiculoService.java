package pe.edu.taller.service;

import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.VehiculoRequest;
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.OrdenServicioRepository;
import pe.edu.taller.repository.VehiculoRepository;

@Service
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final ClienteRepository clienteRepository;
    private final OrdenServicioRepository ordenRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository, ClienteRepository clienteRepository,
            OrdenServicioRepository ordenRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.clienteRepository = clienteRepository;
        this.ordenRepository = ordenRepository;
    }

    @Transactional(readOnly = true)
    public Page<VehiculoResponse> listar(String placa, Pageable pageable) {
        String texto = placa == null ? "" : placa.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        return vehiculoRepository.buscarPorPlaca(texto, pageable).map(VehiculoService::aResponse);
    }

    @Transactional(readOnly = true)
    public VehiculoResponse obtener(Long id) {
        return aResponse(buscarPorId(id));
    }

    @Transactional
    public VehiculoResponse crear(VehiculoRequest request) {
        String placa = normalizarPlaca(request.placa());
        if (vehiculoRepository.existePlaca(placa.replace("-", ""), null)) {
            throw ApiException.conflicto("Ya existe un vehículo con la placa " + placa);
        }
        return aResponse(vehiculoRepository.save(copiar(new Vehiculo(), request, placa)));
    }

    @Transactional
    public VehiculoResponse actualizar(Long id, VehiculoRequest request) {
        Vehiculo vehiculo = buscarPorId(id);
        String placa = normalizarPlaca(request.placa());
        if (vehiculoRepository.existePlaca(placa.replace("-", ""), id)) {
            throw ApiException.conflicto("Ya existe otro vehículo con la placa " + placa);
        }
        return aResponse(vehiculoRepository.save(copiar(vehiculo, request, placa)));
    }

    @Transactional
    public void eliminar(Long id) {
        Vehiculo vehiculo = buscarPorId(id);
        if (ordenRepository.existsByVehiculoId(id)) {
            throw ApiException.conflicto("No se puede eliminar: el vehículo tiene órdenes asociadas");
        }
        vehiculoRepository.delete(vehiculo);
    }

    @Transactional(readOnly = true)
    public Page<VehiculoResponse> listarPorCliente(Long clienteId, Pageable pageable) {
        if (!clienteRepository.existsById(clienteId)) {
            throw ApiException.noEncontrado("No existe el cliente con id " + clienteId);
        }
        return vehiculoRepository.findByClienteId(clienteId, pageable).map(VehiculoService::aResponse);
    }

    private Vehiculo buscarPorId(Long id) {
        return vehiculoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el vehículo con id " + id));
    }

    // El formato lo valida VehiculoRequest; aquí solo mayúsculas y sin espacios.
    static String normalizarPlaca(String placa) {
        return placa.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
    }

    private Vehiculo copiar(Vehiculo vehiculo, VehiculoRequest request, String placa) {
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> ApiException.noEncontrado("No existe el cliente con id " + request.clienteId()));
        vehiculo.setCliente(cliente);
        vehiculo.setPlaca(placa);
        vehiculo.setMarca(request.marca().trim());
        vehiculo.setModelo(request.modelo().trim());
        vehiculo.setAnio(request.anio());
        vehiculo.setColor(limpiar(request.color()));
        vehiculo.setCombustible(limpiar(request.combustible()));
        return vehiculo;
    }

    // Los opcionales vacíos se guardan como NULL, no como "".
    private static String limpiar(String texto) {
        String t = texto == null ? "" : texto.trim();
        return t.isEmpty() ? null : t;
    }

    static VehiculoResponse aResponse(Vehiculo v) {
        return new VehiculoResponse(v.getId(), v.getCliente().getId(), v.getCliente().getNombres(),
                v.getPlaca(), v.getMarca(), v.getModelo(), v.getAnio(), v.getColor(), v.getCombustible());
    }
}
