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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "orden_servicio")
public class OrdenServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehiculo_id")
    private Vehiculo vehiculo;

    // shortcut: id simple, se cambia por la entidad Usuario cuando exista el login.
    private Long mecanicoId;

    private LocalDateTime fechaIngreso;
    private Integer kilometraje;
    private String fallaReportada;
    private String diagnostico;
    private String trabajosRealizados;
    private String prioridad;
    private String estado;

    private LocalDate fechaEntregaEst;

    private LocalDateTime fechaEntrega;
    private BigDecimal total;

    // shortcut: solo getters, el Sprint 2 (órdenes) agrega los setters.
    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public Long getMecanicoId() { return mecanicoId; }
    public LocalDateTime getFechaIngreso() { return fechaIngreso; }
    public Integer getKilometraje() { return kilometraje; }
    public String getFallaReportada() { return fallaReportada; }
    public String getDiagnostico() { return diagnostico; }
    public String getTrabajosRealizados() { return trabajosRealizados; }
    public String getPrioridad() { return prioridad; }
    public String getEstado() { return estado; }
    public LocalDate getFechaEntregaEst() { return fechaEntregaEst; }
    public LocalDateTime getFechaEntrega() { return fechaEntrega; }
    public BigDecimal getTotal() { return total; }
}
