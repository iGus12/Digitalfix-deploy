
package cl.digitalfix.auditoria.productor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorRecuperableException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ProductorAuditoria {

    private static final Logger log =
            LoggerFactory.getLogger(ProductorAuditoria.class);

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String topicoTimeline;

    public ProductorAuditoria(
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${digitalfix.kafka.topico-timeline}")
            String topicoTimeline) {

        this.kafkaTemplate = kafkaTemplate;
        this.topicoTimeline = topicoTimeline;
    }

    // PUBLICAR EVENTO EN EL TOPICO DE AUDITORIA
    public void publicarEvento(AuditoriaMensaje evento) {

        try {

            // Utilizar el ID de la orden como clave
            String clave = evento.ordenId();

            // Spring Kafka serializa automaticamente el evento
            var resultado = kafkaTemplate.send(
                    topicoTimeline,
                    clave,
                    evento
            ).get(10, TimeUnit.SECONDS);

            log.info(
                    "Evento de auditoria publicado: {} | Orden: {} | Topico: {} | Particion: {} | Offset: {}",
                    evento.eventoId(),
                    evento.ordenId(),
                    topicoTimeline,
                    resultado.getRecordMetadata().partition(),
                    resultado.getRecordMetadata().offset()
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new ErrorRecuperableException(
                    "Publicacion Kafka interrumpida",
                    e
            );

        } catch (Exception e) {

            throw new ErrorRecuperableException(
                    "No se pudo publicar el evento de auditoria",
                    e
            );
        }
    }
}
