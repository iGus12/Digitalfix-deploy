package cl.digitalfix.notificacion.evento;

public record OrdenCreadaEvent(
        Long ordenId,
        String usuarioId,
        String correoUsuario
) {
}