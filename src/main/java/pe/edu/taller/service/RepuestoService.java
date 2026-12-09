package pe.edu.taller.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pe.edu.taller.dto.RepuestoRequest;
import pe.edu.taller.dto.RepuestoResponse;

@Service
public class RepuestoService {

    // TODO: inyectar el repositorio por el constructor

    public Page<RepuestoResponse> listar(String buscar, String categoria, boolean stockBajo, Pageable pageable) {
        // TODO: stockBajo: stock menor al mínimo
        throw new UnsupportedOperationException("Falta implementar listar");
    }

    public RepuestoResponse obtener(Long id) {
        // TODO: buscar por id; si no existe, responder 404
        throw new UnsupportedOperationException("Falta implementar obtener");
    }

    public RepuestoResponse crear(RepuestoRequest request) {
        // TODO: código único (409)
        throw new UnsupportedOperationException("Falta implementar crear");
    }

    public RepuestoResponse actualizar(Long id, RepuestoRequest request) {
        // TODO: 404 si no existe; mismas reglas que al crear
        throw new UnsupportedOperationException("Falta implementar actualizar");
    }

    public void desactivar(Long id) {
        // TODO: marcar activo = false
        throw new UnsupportedOperationException("Falta implementar desactivar");
    }
}
