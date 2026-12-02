package cl.digitalfix.auditoria.servicio;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.excepcion.ErrorRecuperableException;
import cl.digitalfix.auditoria.modelo.AuditoriaEvento;
import cl.digitalfix.auditoria.repositorio.AuditoriaRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaRepository repositorio;

    public AuditoriaService(AuditoriaRepository repositorio) {
        this.repositorio = repositorio;
    }

    // Guarda un evento que llego por Kafka
    public void registrar(AuditoriaMensaje datos) {
        validar(datos);

        // Kafka puede entregar un mensaje mas de una vez, asi que se ignora si ya esta guardado
        if (repositorio.existsByEventoId(datos.eventoId())) {
            log.warn("evento {} ya estaba guardado, se ignora", datos.eventoId());
            return;
        }

        AuditoriaEvento evento = new AuditoriaEvento(datos.eventoId(), datos.tipoEvento(), datos.ordenId(),
                datos.usuario(), datos.rol(), datos.fecha(), datos.origen(), datos.detalle());
        try {
            repositorio.save(evento);
            log.info("auditoria guardada: {} orden={} usuario={}", datos.tipoEvento(), datos.ordenId(), datos.usuario());
        } catch (DataIntegrityViolationException e) {
            log.warn("evento {} duplicado, se ignora", datos.eventoId());
        } catch (DataAccessException e) {
            throw new ErrorRecuperableException("no se pudo guardar en la base de datos", e);
        }
    }

    public List<AuditoriaEvento> timelineDeOrden(String ordenId) {
        return repositorio.findByOrdenIdOrderByFechaAsc(ordenId);
    }

    // Busqueda con filtros opcionales: usuario, tipo de evento y rango de fechas
    public List<AuditoriaEvento> buscar(String usuario, String tipoEvento, Instant desde, Instant hasta,
                                        Pageable pagina) {
        Specification<AuditoriaEvento> filtros = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (usuario != null && !usuario.isBlank()) {
                condiciones.add(cb.equal(root.get("usuario"), usuario));
            }
            if (tipoEvento != null && !tipoEvento.isBlank()) {
                condiciones.add(cb.equal(root.get("tipoEvento"), tipoEvento));
            }
            if (desde != null) {
                condiciones.add(cb.greaterThanOrEqualTo(root.get("fecha"), desde));
            }
            if (hasta != null) {
                condiciones.add(cb.lessThanOrEqualTo(root.get("fecha"), hasta));
            }
            return cb.and(condiciones.toArray(new Predicate[0]));
        };
        return repositorio.findAll(filtros, pagina).getContent();
    }

    private void validar(AuditoriaMensaje datos) {
        if (datos == null) {
            throw new ErrorNoRecuperableException("el mensaje esta vacio");
        }
        exigir(datos.eventoId(), "eventoId");
        exigir(datos.tipoEvento(), "tipoEvento");
        exigir(datos.ordenId(), "ordenId");
        exigir(datos.usuario(), "usuario");
        if (datos.fecha() == null) {
            throw new ErrorNoRecuperableException("falta el campo fecha");
        }
    }

    private void exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ErrorNoRecuperableException("falta el campo " + campo);
        }
    }
}
