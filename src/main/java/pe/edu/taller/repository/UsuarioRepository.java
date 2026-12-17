package pe.edu.taller.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.taller.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    List<Usuario> findByActivoTrueAndRolNombreOrderByNombre(String rol);

    boolean existsByCorreoAndIdNot(String correo, Long id);

    // Incluye inactivos: el Administrador tiene que verlos para saber a quién desactivó. Texto vacío = sin ese filtro.
    @Query("SELECT u FROM Usuario u WHERE (:buscar = '' OR LOWER(u.nombre) LIKE CONCAT('%', :buscar, '%')"
            + "      OR LOWER(u.correo) LIKE CONCAT('%', :buscar, '%'))"
            + " AND (:rol = '' OR u.rol.nombre = :rol)")
    Page<Usuario> buscar(String buscar, String rol, Pageable pageable);
}
