package pe.edu.taller.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

public record ErrorResponse(int status, String mensaje, @JsonInclude(JsonInclude.Include.NON_EMPTY) List<String> detalles) {
}
