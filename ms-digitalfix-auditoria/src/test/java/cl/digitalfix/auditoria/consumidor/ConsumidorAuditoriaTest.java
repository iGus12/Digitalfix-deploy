
package cl.digitalfix.auditoria.consumidor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import cl.digitalfix.auditoria.productor.ProductorAuditoria;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConsumidorAuditoriaTest {

    private static final String EVENTO_VALIDO =
            "{\"eventoId\":\"e-1\","
            + "\"tipoEvento\":\"ORDER_CREATED\","
            + "\"ordenId\":\"WO-1\","
            + "\"usuario\":\"cliente1\","
            + "\"rol\":\"CLIENTE\","
            + "\"fecha\":\"2026-01-01T10:00:00Z\","
            + "\"origen\":\"workorders-svc\","
            + "\"detalle\":\"orden creada\"}";

    private static final String EVENTO_WORKORDERS =
            "{\"eventId\":\"550e8400-e29b-41d4-a716-446655440000\","
            + "\"eventType\":\"ORDER_CREATED\","
            + "\"orderId\":1,"
            + "\"serviceName\":\"Mantencion electrica\","
            + "\"status\":\"CREADA\","
            + "\"createdAt\":\"2026-12-01T10:00:00\","
            + "\"closedAt\":null,"
            + "\"timestamp\":\"2026-12-01T10:00:00\","
            + "\"usuario\":\"cliente1\","
            + "\"rol\":\"CLIENTE\"}";

    private AuditoriaService service;
    private ProductorAuditoria productor;
    private ConsumidorAuditoria consumidor;

    @BeforeEach
    void preparar() {

        service = mock(AuditoriaService.class);

        productor = mock(ProductorAuditoria.class);

        consumidor = new ConsumidorAuditoria(
                new ObjectMapper().findAndRegisterModules(),
                service,
                productor
        );
    }

    private ConsumerRecord<String, String> registro(
            String topico,
            String json) {

        return new ConsumerRecord<>(
                topico,
                0,
                5L,
                "WO-1",
                json
        );
    }

    // PRUEBA 1: REGISTRAR EVENTO DE AUDITORIA
    @Test
    void jsonValidoSeEnviaAlService() {

        consumidor.recibir(
                registro("audit.timeline", EVENTO_VALIDO)
        );

        verify(service).registrar(
                any(AuditoriaMensaje.class)
        );

        verify(productor, never()).publicarEvento(any());
    }

    // PRUEBA 2: RECHAZAR JSON INVALIDO
    @Test
    void jsonInvalidoLanzaErrorNoRecuperable() {

        assertThrows(
                ErrorNoRecuperableException.class,
                () -> consumidor.recibir(
                        registro(
                                "workorders.events",
                                "esto no es json"
                        )
                )
        );

        verify(service, never()).registrar(any());

        verify(productor, never()).publicarEvento(any());
    }

    // PRUEBA 3: IGNORAR MENSAJE SIN CONTENIDO
    @Test
    void mensajeSinContenidoSeIgnora() {

        consumidor.recibir(
                registro("workorders.events", null)
        );

        verify(service, never()).registrar(any());

        verify(productor, never()).publicarEvento(any());
    }

    // PRUEBA 4: PUBLICAR EVENTO EN AUDIT.TIMELINE
    @Test
    void eventoWorkordersSePublicaEnTimeline() {

        consumidor.recibir(
                registro(
                        "workorders.events",
                        EVENTO_WORKORDERS
                )
        );

        ArgumentCaptor<AuditoriaMensaje> captor =
                ArgumentCaptor.forClass(
                        AuditoriaMensaje.class
                );

        verify(productor).publicarEvento(captor.capture());

        AuditoriaMensaje evento = captor.getValue();

        assertEquals(
                "550e8400-e29b-41d4-a716-446655440000",
                evento.eventoId()
        );

        assertEquals("ORDER_CREATED", evento.tipoEvento());

        assertEquals("1", evento.ordenId());

        assertEquals("cliente1", evento.usuario());

        assertEquals("CLIENTE", evento.rol());

        assertEquals("workorders-svc", evento.origen());

        assertNotNull(evento.fecha());

        verify(service, never()).registrar(any());
    }

    // PRUEBA 5: RECHAZAR EVENTO INCOMPLETO
    @Test
    void eventoWorkordersIncompletoSeRechaza() {

        assertThrows(
                ErrorNoRecuperableException.class,
                () -> consumidor.recibir(
                        registro("workorders.events", "{}")
                )
        );

        verify(productor, never()).publicarEvento(any());

        verify(service, never()).registrar(any());
    }
}
