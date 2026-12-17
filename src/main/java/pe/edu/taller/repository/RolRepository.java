package pe.edu.taller.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.taller.entity.Rol;

public interface RolRepository extends JpaRepository<Rol, Integer> {
}
