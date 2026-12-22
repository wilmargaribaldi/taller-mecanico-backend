package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Repuesto;

public interface RepuestoRepository extends JpaRepository<Repuesto, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    // Solo activos. Texto vacío = sin ese filtro. Stock bajo: menor al mínimo (cuadernillo de endpoints).
    @Query("SELECT r FROM Repuesto r WHERE r.activo = true"
            + " AND (:buscar = '' OR LOWER(r.nombre) LIKE CONCAT('%', :buscar, '%')"
            + "      OR LOWER(r.codigo) LIKE CONCAT('%', :buscar, '%'))"
            + " AND (:categoria = '' OR LOWER(r.categoria) = :categoria)"
            + " AND (:stockBajo = false OR r.stock < r.stockMinimo)")
    Page<Repuesto> buscar(String buscar, String categoria, boolean stockBajo, Pageable pageable);

    // Comprueba y descuenta en una sola sentencia: 0 filas = no alcanza el stock (o está desactivado).
    @Modifying
    @Query("UPDATE Repuesto r SET r.stock = r.stock - :cantidad"
            + " WHERE r.id = :id AND r.activo = true AND r.stock >= :cantidad")
    int descontarStock(Long id, int cantidad);

    // Sin exigir activo: lo que salió del almacén vuelve aunque el repuesto se haya desactivado.
    @Modifying
    @Query("UPDATE Repuesto r SET r.stock = r.stock + :cantidad WHERE r.id = :id")
    void devolverStock(Long id, int cantidad);
}
