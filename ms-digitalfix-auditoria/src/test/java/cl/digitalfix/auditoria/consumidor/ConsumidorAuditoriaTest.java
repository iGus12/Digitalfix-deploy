
package cl.digitalfix.auditoria.consumidor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.dto.WorkOrderEvent;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import cl.digitalfix.auditoria.productor.ProductorAuditoria;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.errors.SerializationException;

import org.springframework.kafka.support.serializer.JsonDeserializer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

class ConsumidorAuditoriaTest {

    private AuditoriaService service;
    private ProductorAuditoria productor;
    private ConsumidorAuditoria consumidor;

    @BeforeEach
    void preparar() {

        service = mock(AuditoriaService.class);

        productor = mock(ProductorAuditoria.class);

        consumidor = new ConsumidorAuditoria(
                service,
                productor
        );
    }

    private <T> ConsumerRecord<String, T> registro(
            String topico,
            T evento) {

        return new ConsumerRecord<>(
                topico,
                0,
                5L,
                "1",
                evento
        );
    }

    // PRUEBA 1: REGISTRAR EVENTO DE AUDITORIA
    @Test
    void eventoValidoSeEnviaAlService() {

        AuditoriaMensaje evento = new AuditoriaMensaje(
                "e-1",
                "ORDER_CREATED",
                "WO-1",
                "cliente1",
                "CLIENTE",
                Instant.parse("2026-01-01T10:00:00Z"),
                "workorders-svc",
                "orden creada"
        );

        consumidor.recibirEventoAuditoria(
                registro("audit.timeline", evento)
        );

        verify(service).registrar(evento);

        verify(productor, never()).publicarEvento(any());
    }

    // PRUEBA 2: RECHAZAR JSON INVALIDO
    @Test
    void jsonInvalidoSeRechaza() {

        try (JsonDeserializer<WorkOrderEvent> deserializador =
                     new JsonDeserializer<>(
                             WorkOrderEvent.class,
                             false
                     )) {

            byte[] mensaje =
                    "esto no es json".getBytes(
                            StandardCharsets.UTF_8
                    );

            assertThrows(
                    SerializationException.class,
                    () -> deserializador.deserialize(
                            "workorders.events",
                            mensaje
                    )
            );
        }

        verifyNoInteractions(service, productor);
    }

    // PRUEBA 3: RECHAZAR MENSAJE SIN CONTENIDO
    @Test
    void mensajeSinContenidoSeRechaza() {

        assertThrows(
                ErrorNoRecuperableException.class,
                () -> consumidor.recibirEventoWorkOrder(
                        registro("workorders.events", null)
                )
        );

        verifyNoInteractions(service, productor);
    }

    // PRUEBA 4: PUBLICAR EVENTO EN AUDIT.TIMELINE
    @Test
    void eventoWorkordersSePublicaEnTimeline() {

        LocalDateTime fecha =
                LocalDateTime.of(2026, 12, 1, 10, 0);

        WorkOrderEvent evento = new WorkOrderEvent(
                UUID.fromString(
                        "550e8400-e29b-41d4-a716-446655440000"
                ),
                "ORDER_CREATED",
                1L,
                "Mantencion electrica",
                "CREADA",
                fecha,
                null,
                fecha,
                "cliente1",
                "CLIENTE"
        );

        consumidor.recibirEventoWorkOrder(
                registro("workorders.events", evento)
        );

        ArgumentCaptor<AuditoriaMensaje> captor =
                ArgumentCaptor.forClass(
                        AuditoriaMensaje.class
                );

        verify(productor).publicarEvento(captor.capture());

        AuditoriaMensaje resultado = captor.getValue();

        assertEquals(
                "550e8400-e29b-41d4-a716-446655440000",
                resultado.eventoId()
        );

        assertEquals(
                "ORDER_CREATED",
                resultado.tipoEvento()
        );

        assertEquals("1", resultado.ordenId());

        assertEquals("cliente1", resultado.usuario());

        assertEquals("CLIENTE", resultado.rol());

        assertEquals(
                "workorders-svc",
                resultado.origen()
        );

        assertNotNull(resultado.fecha());

        verify(service, never()).registrar(any());
    }

    // PRUEBA 5: RECHAZAR EVENTO INCOMPLETO
    @Test
    void eventoWorkordersIncompletoSeRechaza() {

        WorkOrderEvent evento = new WorkOrderEvent(
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertThrows(
                ErrorNoRecuperableException.class,
                () -> consumidor.recibirEventoWorkOrder(
                        registro("workorders.events", evento)
                )
        );

        verifyNoInteractions(service, productor);
    }
}
