
package cl.digitalfix.auditoria.consumidor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.dto.WorkOrderEvent;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import cl.digitalfix.auditoria.productor.ProductorAuditoria;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.ZoneId;

@Component
public class ConsumidorAuditoria {

    private static final Logger log =
            LoggerFactory.getLogger(ConsumidorAuditoria.class);

    private final AuditoriaService service;
    private final ProductorAuditoria productor;

    public ConsumidorAuditoria(
            AuditoriaService service,
            ProductorAuditoria productor) {

        this.service = service;
        this.productor = productor;
    }

    // RECIBIR EVENTOS DE WORKORDERS
    @KafkaListener(
            topics = "${digitalfix.kafka.topico-eventos}",
            groupId = "${digitalfix.kafka.grupo}",
            containerFactory = "workOrderKafkaListenerFactory"
    )
    public void recibirEventoWorkOrder(
            ConsumerRecord<String, WorkOrderEvent> registro) {

        log.info(
                "[Kafka] topico={} particion={} offset={} clave={}",
                registro.topic(),
                registro.partition(),
                registro.offset(),
                registro.key()
        );

        WorkOrderEvent evento = registro.value();

        AuditoriaMensaje datos = convertirEvento(evento);

        // PUBLICAR EN AUDIT.TIMELINE
        productor.publicarEvento(datos);

        log.info(
                "Evento de orden {} enviado a audit.timeline",
                evento.orderId()
        );
    }

    // RECIBIR EVENTOS DE AUDITORIA
    @KafkaListener(
            topics = "${digitalfix.kafka.topico-timeline}",
            groupId = "${digitalfix.kafka.grupo}",
            containerFactory = "auditoriaKafkaListenerFactory"
    )
    public void recibirEventoAuditoria(
            ConsumerRecord<String, AuditoriaMensaje> registro) {

        log.info(
                "[Kafka] topico={} particion={} offset={} clave={}",
                registro.topic(),
                registro.partition(),
                registro.offset(),
                registro.key()
        );

        AuditoriaMensaje datos = registro.value();

        // REGISTRAR EN ORACLE
        service.registrar(datos);

        log.info(
                "Procesamiento de auditoria completado: {}",
                datos.eventoId()
        );
    }

    // CONVERTIR EVENTO DE WORKORDERS A AUDITORIA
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
