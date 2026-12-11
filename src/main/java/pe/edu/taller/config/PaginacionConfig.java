package pe.edu.taller.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode;
import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;

// Las páginas salen como { content, page: { size, number, totalElements, totalPages } }, no como PageImpl.
// Esta anotación desactiva las propiedades spring.data.web.pageable.*, por eso el límite se fija aquí.
@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = PageSerializationMode.VIA_DTO)
public class PaginacionConfig {

    @Bean
    PageableHandlerMethodArgumentResolverCustomizer limitesDePagina() {
        return resolver -> {
            // Orden fijo por id: sin ORDER BY, MySQL puede repetir o saltar filas entre páginas.
            resolver.setFallbackPageable(PageRequest.of(0, 10, Sort.by("id")));
            resolver.setMaxPageSize(100);
        };
    }
}
