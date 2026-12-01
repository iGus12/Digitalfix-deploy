package cl.digitalfix.auditoria.dto;

import cl.digitalfix.auditoria.modelo.AuditoriaEvento;
import java.time.Instant;


public record AuditoriaEventoDto(
        Long id,
        String eventoId,
        String tipoEvento,
        String ordenId,
        String usuario,
        String rol,
        Instant fecha,
        String origen,
        String detalle) {

    public static AuditoriaEventoDto desde(AuditoriaEvento e) {
        return new AuditoriaEventoDto(e.getId(), e.getEventoId(), e.getTipoEvento(), e.getOrdenId(),
                e.getUsuario(), e.getRol(), e.getFecha(), e.getOrigen(), e.getDetalle());
    }
}
