package pe.edu.taller.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.OrdenResumenResponse;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.OrdenServicioRepository;

@Service
public class OrdenService {

    private final OrdenServicioRepository ordenRepository;
    private final ClienteRepository clienteRepository;

    public OrdenService(OrdenServicioRepository ordenRepository, ClienteRepository clienteRepository) {
        this.ordenRepository = ordenRepository;
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public Page<OrdenResumenResponse> listarPorCliente(Long clienteId, Pageable pageable) {
        if (!clienteRepository.existsById(clienteId)) {
            throw ApiException.noEncontrado("No existe el cliente con id " + clienteId);
        }
        return ordenRepository.findByVehiculoClienteId(clienteId, pageable)
                .map(o -> new OrdenResumenResponse(o.getCodigo(), o.getVehiculo().getPlaca(),
                        o.getFechaIngreso(), o.getEstado()));
    }
}
