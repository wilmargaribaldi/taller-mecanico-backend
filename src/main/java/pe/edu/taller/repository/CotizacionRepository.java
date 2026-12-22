package pe.edu.taller.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.taller.entity.Cotizacion;

public interface CotizacionRepository extends JpaRepository<Cotizacion, Long> {

    // La más reciente con ese estado.
    Optional<Cotizacion> findFirstByOrdenIdAndEstadoOrderByIdDesc(Long ordenId, String estado);
}
