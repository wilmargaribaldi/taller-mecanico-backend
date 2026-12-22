package pe.edu.taller.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.taller.entity.Cotizacion;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    @EntityGraph(attributePaths = "usuario")
    Page<Cotizacion> findByOrdenId(Long ordenId, Pageable pageable);

    // La más reciente con ese estado.
    Optional<Cotizacion> findFirstByOrdenIdAndEstadoOrderByIdDesc(Long ordenId, String estado);
}
