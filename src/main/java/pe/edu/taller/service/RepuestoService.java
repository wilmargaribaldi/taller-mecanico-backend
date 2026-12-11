package pe.edu.taller.service;

import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.RepuestoRequest;
import pe.edu.taller.dto.RepuestoResponse;
import pe.edu.taller.entity.Repuesto;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.RepuestoRepository;

@Service
public class RepuestoService {

    private final RepuestoRepository repuestoRepository;

    public RepuestoService(RepuestoRepository repuestoRepository) {
        this.repuestoRepository = repuestoRepository;
    }

    @Transactional(readOnly = true)
    public Page<RepuestoResponse> listar(String buscar, String categoria, boolean stockBajo, Pageable pageable) {
        return repuestoRepository.buscar(minusculas(buscar), minusculas(categoria), stockBajo, pageable)
                .map(this::aResponse);
    }

    @Transactional(readOnly = true)
    public RepuestoResponse obtener(Long id) {
        return aResponse(buscarPorId(id));
    }

    @Transactional
    public RepuestoResponse crear(RepuestoRequest request) {
        String codigo = normalizarCodigo(request.codigo());
        if (repuestoRepository.existsByCodigo(codigo)) {
            throw ApiException.conflicto("Ya existe un repuesto con el código " + codigo);
        }
        return aResponse(repuestoRepository.save(copiar(new Repuesto(), request, codigo)));
    }

    @Transactional
    public RepuestoResponse actualizar(Long id, RepuestoRequest request) {
        Repuesto repuesto = buscarPorId(id);
        String codigo = normalizarCodigo(request.codigo());
        if (repuestoRepository.existsByCodigoAndIdNot(codigo, id)) {
            throw ApiException.conflicto("Ya existe otro repuesto con el código " + codigo);
        }
        return aResponse(repuestoRepository.save(copiar(repuesto, request, codigo)));
    }

    // No se borra: las órdenes guardan referencias al repuesto.
    @Transactional
    public void desactivar(Long id) {
        Repuesto repuesto = buscarPorId(id);
        repuesto.setActivo(false);
        repuestoRepository.save(repuesto);
    }

    private Repuesto buscarPorId(Long id) {
        return repuestoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el repuesto con id " + id));
    }

    private static String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    private static String minusculas(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }

    private Repuesto copiar(Repuesto repuesto, RepuestoRequest request, String codigo) {
        String categoria = request.categoria() == null ? "" : request.categoria().trim();
        repuesto.setCodigo(codigo);
        repuesto.setNombre(request.nombre().trim());
        repuesto.setCategoria(categoria.isEmpty() ? null : categoria);
        repuesto.setStock(request.stock());
        repuesto.setStockMinimo(request.stockMinimo());
        repuesto.setPrecioVenta(request.precioVenta());
        return repuesto;
    }

    private RepuestoResponse aResponse(Repuesto r) {
        return new RepuestoResponse(r.getId(), r.getCodigo(), r.getNombre(), r.getCategoria(),
                r.getStock(), r.getStockMinimo(), r.getPrecioVenta(), r.getActivo());
    }
}
