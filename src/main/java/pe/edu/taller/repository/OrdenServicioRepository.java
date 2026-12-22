package pe.edu.taller.repository;

import java.math.BigDecimal;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.OrdenServicio;

public interface OrdenServicioRepository extends JpaRepository<OrdenServicio, Long> {

    // El grafo trae el vehículo en la misma consulta (el resumen muestra la placa).
    @EntityGraph(attributePaths = "vehiculo")
    Page<OrdenServicio> findByVehiculoClienteId(Long clienteId, Pageable pageable);

    boolean existsByVehiculoId(Long vehiculoId);

    // SELECT ... FOR UPDATE: dos cambios sobre la misma orden se hacen uno después del otro.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdenServicio o WHERE o.id = :id")
    Optional<OrdenServicio> bloquear(Long id);

    // Texto vacío o null = sin ese filtro. placa es el texto buscado sin guion. hasta es exclusivo.
    @EntityGraph(attributePaths = {"vehiculo.cliente", "mecanico"})
    @Query("SELECT o FROM OrdenServicio o WHERE (:buscar = '' OR LOWER(o.codigo) LIKE CONCAT('%', :buscar, '%')"
            + "      OR LOWER(o.vehiculo.cliente.nombres) LIKE CONCAT('%', :buscar, '%')"
            + "      OR LOWER(REPLACE(o.vehiculo.placa, '-', '')) LIKE CONCAT('%', :placa, '%'))"
            + " AND (:estado = '' OR o.estado = :estado)"
            + " AND (:mecanicoId IS NULL OR o.mecanico.id = :mecanicoId)"
            + " AND (:desde IS NULL OR o.fechaIngreso >= :desde)"
            + " AND (:hasta IS NULL OR o.fechaIngreso < :hasta)")
    Page<OrdenServicio> buscar(String buscar, String placa, String estado, Long mecanicoId,
            LocalDateTime desde, LocalDateTime hasta, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.monto), 0) FROM Pago p WHERE p.orden.id = :ordenId")
    BigDecimal sumaPagos(Long ordenId);

    // null si el vehículo no tiene órdenes; las anuladas no cuentan.
    @Query("SELECT MAX(o.kilometraje) FROM OrdenServicio o"
            + " WHERE o.vehiculo.id = :vehiculoId AND o.estado <> 'CANCELADO'")
    Integer kilometrajeMaximo(Long vehiculoId);
}
