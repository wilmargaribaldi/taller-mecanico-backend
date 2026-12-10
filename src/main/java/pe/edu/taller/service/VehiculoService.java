package pe.edu.taller.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.VehiculoRequest;
import pe.edu.taller.dto.VehiculoResponse;
import pe.edu.taller.entity.Vehiculo;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.VehiculoRepository;

@Service
public class VehiculoService {

    private final VehiculoRepository vehiculoRepository;
    private final ClienteRepository clienteRepository;

    public VehiculoService(VehiculoRepository vehiculoRepository, ClienteRepository clienteRepository) {
        this.vehiculoRepository = vehiculoRepository;
        this.clienteRepository = clienteRepository;
    }

    public Page<VehiculoResponse> listar(String placa, Pageable pageable) {
        // TODO: filtrar por placa
        throw new UnsupportedOperationException("Falta implementar listar");
    }

    public VehiculoResponse obtener(Long id) {
        // TODO: buscar por id; si no existe, responder 404
        throw new UnsupportedOperationException("Falta implementar obtener");
    }

    public VehiculoResponse crear(VehiculoRequest request) {
        // TODO: el cliente existe; placa única (409); año no futuro
        throw new UnsupportedOperationException("Falta implementar crear");
    }

    public VehiculoResponse actualizar(Long id, VehiculoRequest request) {
        // TODO: 404 si no existe; mismas reglas que al crear
        throw new UnsupportedOperationException("Falta implementar actualizar");
    }

    public void eliminar(Long id) {
        // TODO: 404 si no existe
        throw new UnsupportedOperationException("Falta implementar eliminar");
    }

    @Transactional(readOnly = true)
    public Page<VehiculoResponse> listarPorCliente(Long clienteId, Pageable pageable) {
        if (!clienteRepository.existsById(clienteId)) {
            throw ApiException.noEncontrado("No existe el cliente con id " + clienteId);
        }
        return vehiculoRepository.findByClienteId(clienteId, pageable).map(this::aResponse);
    }

    private VehiculoResponse aResponse(Vehiculo v) {
        return new VehiculoResponse(v.getId(), v.getCliente().getId(), v.getCliente().getNombres(),
                v.getPlaca(), v.getMarca(), v.getModelo(), v.getAnio(), v.getColor(), v.getCombustible());
    }
}
