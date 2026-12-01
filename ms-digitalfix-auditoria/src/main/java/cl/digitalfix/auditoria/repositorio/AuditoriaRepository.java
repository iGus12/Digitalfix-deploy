package cl.digitalfix.auditoria.repositorio;

import cl.digitalfix.auditoria.modelo.AuditoriaEvento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditoriaRepository
        extends JpaRepository<AuditoriaEvento, Long>, JpaSpecificationExecutor<AuditoriaEvento> {

    boolean existsByEventoId(String eventoId);

    List<AuditoriaEvento> findByOrdenIdOrderByFechaAsc(String ordenId);
}
