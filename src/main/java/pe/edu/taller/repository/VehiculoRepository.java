package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.taller.entity.Vehiculo;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    // El grafo trae el cliente en la misma consulta (VehiculoResponse lleva clienteNombres).
    @EntityGraph(attributePaths = "cliente")
    Page<Vehiculo> findByClienteId(Long clienteId, Pageable pageable);

    boolean existsByClienteId(Long clienteId);
}
