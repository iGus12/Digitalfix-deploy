
package cl.digitalfix.auditoria.productor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorRecuperableException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;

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
    private final ObjectMapper mapper;
    private final String topicoTimeline;

    public ProductorAuditoria(
            KafkaTemplate<Object, Object> kafkaTemplate,
            ObjectMapper mapper,
            @Value("${digitalfix.kafka.topico-timeline}")
            String topicoTimeline) {

        this.kafkaTemplate = kafkaTemplate;
        this.mapper = mapper;
        this.topicoTimeline = topicoTimeline;
    }

    // PUBLICAR EVENTO EN EL TOPICO DE AUDITORIA
    public void publicarEvento(AuditoriaMensaje evento) {

        try {

            String mensajeJson =
                    mapper.writeValueAsString(evento);

            String clave = evento.eventoId();

            var resultado = kafkaTemplate.send(
                    topicoTimeline,
                    clave,
                    mensajeJson
            ).get(10, TimeUnit.SECONDS);

            log.info(
                    "Evento de auditoria publicado: {} | Topico: {} | Particion: {} | Offset: {}",
                    evento.eventoId(),
                    topicoTimeline,
                    resultado.getRecordMetadata().partition(),
                    resultado.getRecordMetadata().offset()
            );

        } catch (JsonProcessingException e) {

            throw new IllegalArgumentException(
                    "No se pudo convertir el evento de auditoria a JSON",
                    e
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
