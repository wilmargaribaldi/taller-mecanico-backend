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

@Entity
@Table(name = "detalle_servicio")
public class DetalleServicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id")
    private OrdenServicio orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;

    private Integer cantidad;

    // Copia del precio del catálogo al momento de crear la orden.
    private BigDecimal precio;

    protected DetalleServicio() {
    }

    public DetalleServicio(OrdenServicio orden, Servicio servicio, Integer cantidad, BigDecimal precio) {
        this.orden = orden;
        this.servicio = servicio;
        this.cantidad = cantidad;
        this.precio = precio;
    }

    public Long getId() { return id; }
    public Servicio getServicio() { return servicio; }
    public Integer getCantidad() { return cantidad; }
    public BigDecimal getPrecio() { return precio; }
}
