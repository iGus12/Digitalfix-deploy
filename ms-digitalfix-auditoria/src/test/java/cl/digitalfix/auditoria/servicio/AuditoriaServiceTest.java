package cl.digitalfix.auditoria.servicio;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.excepcion.ErrorRecuperableException;
import cl.digitalfix.auditoria.modelo.AuditoriaEvento;
import cl.digitalfix.auditoria.repositorio.AuditoriaRepository;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

class AuditoriaServiceTest {

    private AuditoriaRepository repositorio;
    private AuditoriaService service;

    @BeforeEach
    void preparar() {
        repositorio = mock(AuditoriaRepository.class);
        service = new AuditoriaService(repositorio);
    }

    private AuditoriaMensaje evento(String eventoId, String tipoEvento) {
        return new AuditoriaMensaje(eventoId, tipoEvento, "WO-1", "cliente1", "CLIENTE",
                Instant.parse("2026-01-01T10:00:00Z"), "workorders-svc", "orden creada");
    }

    @Test
    void guardaUnEventoValido() {
        service.registrar(evento("e-1", "ORDER_CREATED"));

        verify(repositorio).save(any(AuditoriaEvento.class));
    }

    @Test
    void noGuardaUnEventoRepetido() {
        when(repositorio.existsByEventoId("e-1")).thenReturn(true);

        service.registrar(evento("e-1", "ORDER_CREATED"));

        verify(repositorio, never()).save(any());
    }

    @Test
    void faltaTipoEventoEsErrorNoRecuperable() {
        assertThrows(ErrorNoRecuperableException.class,
                () -> service.registrar(evento("e-1", " ")));

        verify(repositorio, never()).save(any());
    }

    @Test
    void falloDeBaseDeDatosEsErrorRecuperable() {
        when(repositorio.save(any())).thenThrow(new DataAccessResourceFailureException("base caida"));

        assertThrows(ErrorRecuperableException.class,
                () -> service.registrar(evento("e-1", "ORDER_CREATED")));
    }
}
