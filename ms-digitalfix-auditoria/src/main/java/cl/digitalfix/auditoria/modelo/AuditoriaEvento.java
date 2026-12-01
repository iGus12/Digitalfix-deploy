package cl.digitalfix.auditoria.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "AUDITORIA_EVENTO", indexes = {
        @Index(name = "IDX_AUDITORIA_ORDEN", columnList = "ORDEN_ID"),
        @Index(name = "IDX_AUDITORIA_USUARIO", columnList = "USUARIO"),
        @Index(name = "IDX_AUDITORIA_FECHA", columnList = "FECHA")
})
public class AuditoriaEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "seq_auditoria")
    @SequenceGenerator(name = "seq_auditoria", sequenceName = "SEQ_AUDITORIA", allocationSize = 1)
    private Long id;

    @Column(name = "EVENTO_ID", nullable = false, unique = true, length = 64)
    private String eventoId;

    @Column(name = "TIPO_EVENTO", nullable = false, length = 40)
    private String tipoEvento;

    @Column(name = "ORDEN_ID", nullable = false, length = 40)
    private String ordenId;

    @Column(name = "USUARIO", nullable = false, length = 100)
    private String usuario;

    @Column(name = "ROL", length = 40)
    private String rol;

    @Column(name = "FECHA", nullable = false)
    private Instant fecha;

    @Column(name = "ORIGEN", length = 100)
    private String origen;

    @Column(name = "DETALLE", length = 500)
    private String detalle;

    protected AuditoriaEvento() {
        // lo pide JPA
    }

    public AuditoriaEvento(String eventoId, String tipoEvento, String ordenId, String usuario,
                           String rol, Instant fecha, String origen, String detalle) {
        this.eventoId = eventoId;
        this.tipoEvento = tipoEvento;
        this.ordenId = ordenId;
        this.usuario = usuario;
        this.rol = rol;
        this.fecha = fecha;
        this.origen = origen;
        this.detalle = detalle;
    }

    public Long getId() { return id; }

    public String getEventoId() { return eventoId; }

    public String getTipoEvento() { return tipoEvento; }

    public String getOrdenId() { return ordenId; }

    public String getUsuario() { return usuario; }

    public String getRol() { return rol; }

    public Instant getFecha() { return fecha; }

    public String getOrigen() { return origen; }

    public String getDetalle() { return detalle; }
}
