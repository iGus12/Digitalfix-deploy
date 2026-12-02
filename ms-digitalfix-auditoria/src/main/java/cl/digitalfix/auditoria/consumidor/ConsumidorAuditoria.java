
package cl.digitalfix.auditoria.consumidor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.dto.WorkOrderEvent;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import cl.digitalfix.auditoria.productor.ProductorAuditoria;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.ZoneId;

@Component
public class ConsumidorAuditoria {

    private static final Logger log =
            LoggerFactory.getLogger(ConsumidorAuditoria.class);

    private final ObjectMapper mapper;
    private final AuditoriaService service;
    private final ProductorAuditoria productor;

    @Value("${digitalfix.kafka.topico-eventos:workorders.events}")
    private String topicoEventos = "workorders.events";

    public ConsumidorAuditoria(
            ObjectMapper mapper,
            AuditoriaService service,
            ProductorAuditoria productor) {

        this.mapper = mapper;
        this.service = service;
        this.productor = productor;
    }

    @KafkaListener(
            topics = {
                    "${digitalfix.kafka.topico-eventos}",
                    "${digitalfix.kafka.topico-timeline}"
            },
            groupId = "${digitalfix.kafka.grupo}"
    )
    public void recibir(ConsumerRecord<String, String> registro) {

        log.info(
                "[kafka] topico={} particion={} offset={} clave={}",
                registro.topic(),
                registro.partition(),
                registro.offset(),
                registro.key()
        );

        if (registro.value() == null) {

            log.warn("[kafka] mensaje sin contenido, se ignora");

            return;
        }

        try {

            // PRIMER TOPICO: EVENTOS DE WORKORDERS
            if (topicoEventos.equals(registro.topic())) {

                WorkOrderEvent evento = mapper.readValue(
                        registro.value(),
                        WorkOrderEvent.class
                );

                AuditoriaMensaje datos = convertirEvento(evento);

                // PUBLICAR EN AUDIT.TIMELINE
                productor.publicarEvento(datos);

                log.info(
                        "Evento de orden {} enviado a audit.timeline",
                        evento.orderId()
                );

            } else {

                // SEGUNDO TOPICO: EVENTOS DE AUDITORIA
                AuditoriaMensaje datos = mapper.readValue(
                        registro.value(),
                        AuditoriaMensaje.class
                );

                // REGISTRAR EN ORACLE
                service.registrar(datos);

                log.info(
                        "Procesamiento de auditoria completado: {}",
                        datos.eventoId()
                );
            }

        } catch (JsonProcessingException e) {

            throw new ErrorNoRecuperableException(
                    "json invalido",
                    e
            );
        }
    }

    // CONVERTIR EVENTO DE WORKORDERS
    private AuditoriaMensaje convertirEvento(WorkOrderEvent evento) {

        if (evento == null ||
                evento.eventId() == null ||
                evento.orderId() == null ||
                evento.eventType() == null ||
                evento.eventType().isBlank() ||
                evento.timestamp() == null ||
                evento.usuario() == null ||
                evento.usuario().isBlank()) {

            throw new ErrorNoRecuperableException(
                    "Evento de Workorders incompleto"
            );
        }

        String detalle =
                "Servicio: " + evento.serviceName()
                + " | Estado: " + evento.status();

        return new AuditoriaMensaje(
                evento.eventId().toString(),
                evento.eventType(),
                evento.orderId().toString(),
                evento.usuario(),
                evento.rol(),
                evento.timestamp()
                        .atZone(ZoneId.systemDefault())
                        .toInstant(),
                "workorders-svc",
                detalle
        );
    }
}
