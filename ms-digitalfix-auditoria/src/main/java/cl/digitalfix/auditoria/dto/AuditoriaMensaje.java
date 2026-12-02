package cl.digitalfix.auditoria.dto;

import java.time.Instant;
public record AuditoriaMensaje(
        String eventoId,
        String tipoEvento,
        String ordenId,
        String usuario,
        String rol,
        Instant fecha,
        String origen,
        String detalle) {
}
