package pe.edu.taller.service;

import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.taller.dto.MecanicoResponse;
import pe.edu.taller.dto.UsuarioEdicion;
import pe.edu.taller.dto.UsuarioRequest;
import pe.edu.taller.dto.UsuarioResponse;
import pe.edu.taller.entity.Rol;
import pe.edu.taller.entity.Usuario;
import pe.edu.taller.exception.ApiException;
import pe.edu.taller.repository.RolRepository;
import pe.edu.taller.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(String buscar, String rol, Pageable pageable) {
        return usuarioRepository.buscar(minusculas(buscar), rol == null ? "" : rol.trim().toUpperCase(Locale.ROOT), pageable)
                .map(this::aResponse);
    }

    @Transactional(readOnly = true)
    public List<MecanicoResponse> listarMecanicos() {
        return usuarioRepository.findByActivoTrueAndRolNombreOrderByNombre("MECANICO").stream()
                .map(u -> new MecanicoResponse(u.getId(), u.getNombre())).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return aResponse(buscarPorId(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        String correo = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw ApiException.conflicto("Ya existe un usuario con el correo " + correo);
        }
        Usuario usuario = new Usuario();
        usuario.setPasswordHash(passwordEncoder.encode(request.password()));
        usuario.setActivo(true);
        return aResponse(usuarioRepository.save(copiar(usuario, request.nombre(), correo, request.rolId())));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioEdicion request) {
        Usuario usuario = buscarPorId(id);
        String correo = normalizarCorreo(request.correo());
        if (usuarioRepository.existsByCorreoAndIdNot(correo, id)) {
            throw ApiException.conflicto("Ya existe otro usuario con el correo " + correo);
        }
        return aResponse(usuarioRepository.save(copiar(usuario, request.nombre(), correo, request.rolId())));
    }

    // No se borra: las órdenes, pagos y el historial de estados guardan quién los hizo.
    // correoActual: el Administrador no puede desactivarse a sí mismo (se quedaría sin acceso).
    @Transactional
    public void desactivar(Long id, String correoActual) {
        Usuario usuario = buscarPorId(id);
        if (usuario.getCorreo().equalsIgnoreCase(correoActual)) {
            throw ApiException.conflicto("No puedes desactivar tu propio usuario");
        }
        usuario.setActivo(false);
        usuarioRepository.save(usuario);
    }

    private Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el usuario con id " + id));
    }

    private Usuario copiar(Usuario usuario, String nombre, String correo, Integer rolId) {
        Rol rol = rolRepository.findById(rolId)
                .orElseThrow(() -> ApiException.invalido("No existe el rol con id " + rolId));
        usuario.setNombre(nombre.trim());
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        return usuario;
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static String minusculas(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }

    private UsuarioResponse aResponse(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol().getNombre(), u.getActivo());
    }
}
