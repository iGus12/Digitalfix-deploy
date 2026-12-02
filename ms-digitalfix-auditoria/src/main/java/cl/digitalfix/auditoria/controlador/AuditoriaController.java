package cl.digitalfix.auditoria.controlador;

import cl.digitalfix.auditoria.dto.AuditoriaEventoDto;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/audit")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    // GET /api/audit/eventos?usuario=juan&tipoEvento=ORDER_CLOSED&desde=2026-01-01T00:00:00Z&hasta=...
    @GetMapping("/eventos")
    public List<AuditoriaEventoDto> listar(
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String tipoEvento,
            @RequestParam(required = false) Instant desde,
            @RequestParam(required = false) Instant hasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {

        int tamanoFinal = Math.min(Math.max(tamano, 1), 100);
        PageRequest paginacion = PageRequest.of(Math.max(pagina, 0), tamanoFinal, Sort.by("fecha").descending());

        return service.buscar(usuario, tipoEvento, desde, hasta, paginacion)
                .stream()
                .map(AuditoriaEventoDto::desde)
                .toList();
    }

    // GET /api/audit/ordenes/WO-1/timeline
    @GetMapping("/ordenes/{ordenId}/timeline")
    public List<AuditoriaEventoDto> timeline(@PathVariable String ordenId) {
        return service.timelineDeOrden(ordenId)
                .stream()
                .map(AuditoriaEventoDto::desde)
                .toList();
    }
}
