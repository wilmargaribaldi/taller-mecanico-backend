package pe.edu.taller.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Cotizacion;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    // SELECT ... FOR UPDATE: lee el estado ya confirmado aunque otra respuesta se esté guardando.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cotizacion c WHERE c.id = :id")
    Optional<Cotizacion> bloquear(Long id);

    @EntityGraph(attributePaths = "usuario")
    Page<Cotizacion> findByOrdenId(Long ordenId, Pageable pageable);

    // La más reciente con ese estado.
    Optional<Cotizacion> findFirstByOrdenIdAndEstadoOrderByIdDesc(Long ordenId, String estado);
}
