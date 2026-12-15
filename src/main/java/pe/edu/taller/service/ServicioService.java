package pe.edu.taller.service;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.ServicioRequest;
import pe.edu.taller.dto.ServicioResponse;
import pe.edu.taller.entity.Servicio;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ServicioRepository;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;

    public ServicioService(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listar(String buscar) {
        String texto = buscar == null ? "" : buscar.trim().toLowerCase(Locale.ROOT);
        return servicioRepository.buscar(texto).stream().map(this::aResponse).toList();
    }

    @Transactional
    public ServicioResponse crear(ServicioRequest request) {
        String nombre = request.nombre().trim();
        if (servicioRepository.existsByNombreIgnoreCase(nombre)) {
            throw ApiException.conflicto("Ya existe un servicio con el nombre " + nombre);
        }
        return aResponse(servicioRepository.save(copiar(new Servicio(), request, nombre)));
    }

    @Transactional
    public ServicioResponse actualizar(Integer id, ServicioRequest request) {
        Servicio servicio = buscarPorId(id);
        String nombre = request.nombre().trim();
        if (servicioRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw ApiException.conflicto("Ya existe otro servicio con el nombre " + nombre);
        }
        return aResponse(servicioRepository.save(copiar(servicio, request, nombre)));
    }

    // No se borra: las órdenes guardan referencias al servicio.
    @Transactional
    public void desactivar(Integer id) {
        Servicio servicio = buscarPorId(id);
        servicio.setActivo(false);
        servicioRepository.save(servicio);
    }

    private Servicio buscarPorId(Integer id) {
        return servicioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el servicio con id " + id));
    }

    private Servicio copiar(Servicio servicio, ServicioRequest request, String nombre) {
        String descripcion = request.descripcion() == null ? "" : request.descripcion().trim();
        servicio.setNombre(nombre);
        servicio.setDescripcion(descripcion.isEmpty() ? null : descripcion);
        servicio.setPrecioBase(request.precioBase());
        return servicio;
    }

    private ServicioResponse aResponse(Servicio s) {
        return new ServicioResponse(s.getId(), s.getNombre(), s.getDescripcion(), s.getPrecioBase(), s.getActivo());
    }
}
