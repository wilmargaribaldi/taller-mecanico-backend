package pe.edu.taller.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cotizacion")
public class Cotizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id")
    private OrdenServicio orden;

    private BigDecimal monto;
    private String estado;
    private LocalDateTime fechaEmision;
    private LocalDateTime fechaRespuesta;
    private String medioRespuesta;

    // Quien registró la respuesta del cliente.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    protected Cotizacion() {
    }

    public Cotizacion(OrdenServicio orden, BigDecimal monto, LocalDateTime fechaEmision) {
        this.orden = orden;
        this.monto = monto;
        this.estado = "PENDIENTE";
        this.fechaEmision = fechaEmision;
    }

    public void responder(String estado, String medio, Usuario usuario, LocalDateTime fecha) {
        this.estado = estado;
        this.medioRespuesta = medio;
        this.usuario = usuario;
        this.fechaRespuesta = fecha;
    }

    public Long getId() { return id; }
    public OrdenServicio getOrden() { return orden; }
    public BigDecimal getMonto() { return monto; }
    public String getEstado() { return estado; }
    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public LocalDateTime getFechaRespuesta() { return fechaRespuesta; }
    public String getMedioRespuesta() { return medioRespuesta; }
    public Usuario getUsuario() { return usuario; }
}
