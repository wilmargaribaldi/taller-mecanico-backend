package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.taller.entity.OrdenServicio;

public interface OrdenServicioRepository extends JpaRepository<OrdenServicio, Long> {

    // El grafo trae el vehículo en la misma consulta (el resumen muestra la placa).
    @EntityGraph(attributePaths = "vehiculo")
    Page<OrdenServicio> findByVehiculoClienteId(Long clienteId, Pageable pageable);

    boolean existsByVehiculoId(Long vehiculoId);
}
