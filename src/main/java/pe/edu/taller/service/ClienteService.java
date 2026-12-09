package pe.edu.taller.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pe.edu.taller.dto.ClienteRequest;
import pe.edu.taller.dto.ClienteResponse;

@Service
public class ClienteService {

    // TODO: inyectar el repositorio por el constructor

    public Page<ClienteResponse> listar(String buscar, Pageable pageable) {
        // TODO: buscar por nombre o documento
        throw new UnsupportedOperationException("Falta implementar listar");
    }

    public ClienteResponse obtener(Long id) {
        // TODO: buscar por id; si no existe, responder 404
        throw new UnsupportedOperationException("Falta implementar obtener");
    }

    public ClienteResponse crear(ClienteRequest request) {
        // TODO: documento único (409); DNI de 8 dígitos
        throw new UnsupportedOperationException("Falta implementar crear");
    }

    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        // TODO: 404 si no existe; mismas reglas que al crear
        throw new UnsupportedOperationException("Falta implementar actualizar");
    }

    public void eliminar(Long id) {
        // TODO: 404 si no existe; 409 si tiene vehículos
        throw new UnsupportedOperationException("Falta implementar eliminar");
    }
}
