
package cl.digitalfix.auditoria.productor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;

class ProductorAuditoriaTest {

    private KafkaTemplate<Object, Object> kafkaTemplate;
    private ProductorAuditoria productor;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparar() {

        kafkaTemplate = mock(KafkaTemplate.class);

        productor = new ProductorAuditoria(
                kafkaTemplate,
                "audit.timeline"
        );
    }

    // COMPROBAR QUE SE UTILIZA EL ID DE LA ORDEN COMO KEY
    @Test
    @SuppressWarnings("unchecked")
    void debePublicarUsandoOrdenIdComoClave() {

        AuditoriaMensaje evento = new AuditoriaMensaje(
                "evento-001",
                "ORDER_CREATED",
                "orden-15",
                "cliente1",
                "CLIENTE",
                Instant.now(),
                "workorders-svc",
                "Orden creada correctamente"
        );

        SendResult<Object, Object> resultado =
                mock(SendResult.class);

        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("audit.timeline", 0),
                0L,
                0,
                System.currentTimeMillis(),
                0,
                0
        );

        when(resultado.getRecordMetadata())
                .thenReturn(metadata);

        when(kafkaTemplate.send(
                "audit.timeline",
                evento.ordenId(),
                evento
        )).thenReturn(
                CompletableFuture.completedFuture(resultado)
        );

        productor.publicarEvento(evento);

        // Verificar que la clave corresponde a la orden
        verify(kafkaTemplate, times(1)).send(
                "audit.timeline",
                "orden-15",
                evento
        );

        // Verificar que no se utiliza el ID del evento
        verify(kafkaTemplate, never()).send(
                "audit.timeline",
                "evento-001",
                evento
        );
    }
}
