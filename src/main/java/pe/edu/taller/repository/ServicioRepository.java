package pe.edu.taller.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Servicio;

public interface ServicioRepository extends JpaRepository<Servicio, Integer> {

    // El nombre es único en toda la tabla, también entre los inactivos.
    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);

    // Solo activos. Texto vacío = sin filtro.
    @Query("SELECT s FROM Servicio s WHERE s.activo = true"
            + " AND (:buscar = '' OR LOWER(s.nombre) LIKE CONCAT('%', :buscar, '%'))"
            + " ORDER BY s.nombre")
    List<Servicio> buscar(String buscar);
}
