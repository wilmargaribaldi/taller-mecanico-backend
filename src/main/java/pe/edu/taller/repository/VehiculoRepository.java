package pe.edu.taller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Vehiculo;

public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    // El grafo trae el cliente en la misma consulta (VehiculoResponse lleva clienteNombres).
    @EntityGraph(attributePaths = "cliente")
    Page<Vehiculo> findByClienteId(Long clienteId, Pageable pageable);

    // Compara sin guion para que "ABC123" encuentre "ABC-123"; texto vacío trae todos.
    @EntityGraph(attributePaths = "cliente")
    @Query("SELECT v FROM Vehiculo v WHERE REPLACE(v.placa, '-', '') LIKE CONCAT('%', :placa, '%')")
    Page<Vehiculo> buscarPorPlaca(String placa, Pageable pageable);

    boolean existsByClienteId(Long clienteId);

    // Placa sin guion: "ABC123" y "ABC-123" cuentan como la misma. excluirId es null al crear.
    @Query("SELECT COUNT(v) > 0 FROM Vehiculo v WHERE REPLACE(v.placa, '-', '') = :placa"
            + " AND (:excluirId IS NULL OR v.id <> :excluirId)")
    boolean existePlaca(String placa, Long excluirId);
}
