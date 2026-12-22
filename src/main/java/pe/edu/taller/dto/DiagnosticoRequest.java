package pe.edu.taller.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

// Solo se actualiza lo que llega: un campo ausente o en blanco conserva su valor.
public record DiagnosticoRequest(
        @Size(max = 500) String diagnostico,
        @Size(max = 500) String trabajosRealizados
) {

    public DiagnosticoRequest {
        diagnostico = limpiar(diagnostico);
        trabajosRealizados = limpiar(trabajosRealizados);
    }

    private static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    @AssertTrue(message = "Envíe el diagnóstico o los trabajos realizados")
    public boolean isConDatos() {
        return diagnostico != null || trabajosRealizados != null;
    }
}
