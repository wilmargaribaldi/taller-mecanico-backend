package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.OrdenServicio;

public interface OrdenServicioRepository extends JpaRepository<OrdenServicio, Long> {

    // El grafo trae el vehículo en la misma consulta (el resumen muestra la placa).
    @EntityGraph(attributePaths = "vehiculo")
    Page<OrdenServicio> findByVehiculoClienteId(Long clienteId, Pageable pageable);

    boolean existsByVehiculoId(Long vehiculoId);

    // null si el vehículo no tiene órdenes; las anuladas no cuentan.
    @Query("SELECT MAX(o.kilometraje) FROM OrdenServicio o"
            + " WHERE o.vehiculo.id = :vehiculoId AND o.estado <> 'CANCELADO'")
    Integer kilometrajeMaximo(Long vehiculoId);
}
