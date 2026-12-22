package pe.edu.taller.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_estado")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id")
    private OrdenServicio orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    private String estado;
    private LocalDateTime fecha;
    private String comentario;

    protected HistorialEstado() {
    }

    public HistorialEstado(OrdenServicio orden, Usuario usuario, String estado, LocalDateTime fecha,
            String comentario) {
        this.orden = orden;
        this.usuario = usuario;
        this.estado = estado;
        this.fecha = fecha;
        this.comentario = comentario;
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getEstado() { return estado; }
    public LocalDateTime getFecha() { return fecha; }
    public String getComentario() { return comentario; }
}
