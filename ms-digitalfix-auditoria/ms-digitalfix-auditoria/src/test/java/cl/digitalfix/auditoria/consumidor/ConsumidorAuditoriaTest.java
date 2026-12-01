package cl.digitalfix.auditoria.consumidor;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsumidorAuditoriaTest {

    private static final String EVENTO_VALIDO = "{\"eventoId\":\"e-1\",\"tipoEvento\":\"ORDER_CREATED\","
            + "\"ordenId\":\"WO-1\",\"usuario\":\"cliente1\",\"rol\":\"CLIENTE\","
            + "\"fecha\":\"2026-01-01T10:00:00Z\",\"origen\":\"workorders-svc\",\"detalle\":\"orden creada\"}";

    private AuditoriaService service;
    private ConsumidorAuditoria consumidor;

    @BeforeEach
    void preparar() {
        service = mock(AuditoriaService.class);
        consumidor = new ConsumidorAuditoria(new ObjectMapper().findAndRegisterModules(), service);
    }

    private ConsumerRecord<String, String> registro(String json) {
        return new ConsumerRecord<>("workorders.events", 0, 5L, "WO-1", json);
    }

    @Test
    void jsonValidoSeEnviaAlService() {
        consumidor.recibir(registro(EVENTO_VALIDO));

        verify(service).registrar(any(AuditoriaMensaje.class));
    }

    @Test
    void jsonInvalidoLanzaErrorNoRecuperable() {
        assertThrows(ErrorNoRecuperableException.class,
                () -> consumidor.recibir(registro("esto no es json")));

        verify(service, never()).registrar(any());
    }

    @Test
    void mensajeSinContenidoSeIgnora() {
        consumidor.recibir(registro(null));

        verify(service, never()).registrar(any());
    }
}
