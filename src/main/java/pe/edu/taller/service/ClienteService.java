package pe.edu.taller.service;

import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.ClienteRequest;
import pe.edu.taller.dto.ClienteResponse;
import pe.edu.taller.entity.Cliente;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.ClienteRepository;
import pe.edu.taller.repository.VehiculoRepository;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final VehiculoRepository vehiculoRepository;

    public ClienteService(ClienteRepository clienteRepository, VehiculoRepository vehiculoRepository) {
        this.clienteRepository = clienteRepository;
        this.vehiculoRepository = vehiculoRepository;
    }

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(String buscar, Pageable pageable) {
        String texto = buscar == null ? "" : buscar.trim();
        Page<Cliente> pagina = texto.isEmpty()
                ? clienteRepository.findAll(pageable)
                : clienteRepository.findByNombresContainingIgnoreCaseOrNumeroDocumentoContaining(texto, texto, pageable);
        return pagina.map(ClienteService::aResponse);
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return aResponse(buscarPorId(id));
    }

    @Transactional
    public ClienteResponse crear(ClienteRequest request) {
        String documento = request.numeroDocumento().trim();
        if (clienteRepository.existsByNumeroDocumento(documento)) {
            throw ApiException.conflicto("Ya existe un cliente con el documento " + documento);
        }
        return aResponse(clienteRepository.save(copiar(new Cliente(), request)));
    }

    @Transactional
    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        Cliente cliente = buscarPorId(id);
        String documento = request.numeroDocumento().trim();
        if (clienteRepository.existsByNumeroDocumentoAndIdNot(documento, id)) {
            throw ApiException.conflicto("Ya existe otro cliente con el documento " + documento);
        }
        return aResponse(clienteRepository.save(copiar(cliente, request)));
    }

    @Transactional
    public void eliminar(Long id) {
        Cliente cliente = buscarPorId(id);
        if (vehiculoRepository.existsByClienteId(id)) {
            throw ApiException.conflicto("No se puede eliminar: el cliente tiene vehículos asociados");
        }
        clienteRepository.delete(cliente);
    }

    private Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el cliente con id " + id));
    }

    private Cliente copiar(Cliente cliente, ClienteRequest request) {
        cliente.setTipoDocumento(request.tipoDocumento().trim().toUpperCase(Locale.ROOT));
        cliente.setNumeroDocumento(request.numeroDocumento().trim());
        cliente.setNombres(request.nombres().trim());
        cliente.setTelefono(limpiar(request.telefono()));
        cliente.setCorreo(limpiar(request.correo()));
        cliente.setDireccion(limpiar(request.direccion()));
        return cliente;
    }

    // Los opcionales vacíos se guardan como NULL, no como "".
    private static String limpiar(String texto) {
        String t = texto == null ? "" : texto.trim();
        return t.isEmpty() ? null : t;
    }

    static ClienteResponse aResponse(Cliente c) {
        return new ClienteResponse(c.getId(), c.getTipoDocumento(), c.getNumeroDocumento(),
                c.getNombres(), c.getTelefono(), c.getCorreo(), c.getDireccion());
    }
}
