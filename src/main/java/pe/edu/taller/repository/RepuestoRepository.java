package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Repuesto;

public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    // Solo activos. Texto vacío = sin ese filtro. Stock bajo: igual o menor al mínimo (HU-13, RF de alerta).
    @Query("SELECT r FROM Repuesto r WHERE r.activo = true"
            + " AND (:buscar = '' OR LOWER(r.nombre) LIKE CONCAT('%', :buscar, '%')"
            + "      OR LOWER(r.codigo) LIKE CONCAT('%', :buscar, '%'))"
            + " AND (:categoria = '' OR LOWER(r.categoria) = :categoria)"
            + " AND (:stockBajo = false OR r.stock <= r.stockMinimo)")
    Page<Repuesto> buscar(String buscar, String categoria, boolean stockBajo, Pageable pageable);
}
