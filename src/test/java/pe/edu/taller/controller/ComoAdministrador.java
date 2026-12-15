package pe.edu.taller.controller;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import pe.edu.taller.config.ErrorSeguridad;
import pe.edu.taller.config.SecurityConfig;

/** Para los @WebMvcTest que prueban el controlador, no la seguridad: carga la seguridad real y entra como Administrador. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import({SecurityConfig.class, ErrorSeguridad.class})
@MockBean(JwtDecoder.class)
@WithMockUser(roles = "ADMINISTRADOR")
public @interface ComoAdministrador {
}
