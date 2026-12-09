package pe.edu.taller.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pe.edu.taller.dto.VehiculoRequest;
import pe.edu.taller.dto.VehiculoResponse;

@Service
public class VehiculoService {

    // TODO: inyectar el repositorio por el constructor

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

    public List<VehiculoResponse> listarPorCliente(Long clienteId) {
        // TODO: 404 si el cliente no existe
        throw new UnsupportedOperationException("Falta implementar listarPorCliente");
    }
}
