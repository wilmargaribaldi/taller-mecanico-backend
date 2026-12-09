package pe.edu.taller.service;

import java.util.List;
import org.springframework.stereotype.Service;
import pe.edu.taller.dto.ServicioRequest;
import pe.edu.taller.dto.ServicioResponse;

@Service
public class ServicioService {

    // TODO: inyectar el repositorio por el constructor

    public List<ServicioResponse> listar(String buscar) {
        // TODO: solo activos
        throw new UnsupportedOperationException("Falta implementar listar");
    }

    public ServicioResponse crear(ServicioRequest request) {
        // TODO: nombre único (409)
        throw new UnsupportedOperationException("Falta implementar crear");
    }

    public ServicioResponse actualizar(Integer id, ServicioRequest request) {
        // TODO: 404 si no existe; mismas reglas que al crear
        throw new UnsupportedOperationException("Falta implementar actualizar");
    }

    public void desactivar(Integer id) {
        // TODO: marcar activo = false
        throw new UnsupportedOperationException("Falta implementar desactivar");
    }
}
