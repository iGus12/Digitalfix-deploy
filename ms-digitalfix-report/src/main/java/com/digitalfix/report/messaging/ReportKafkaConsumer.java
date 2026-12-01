
package com.digitalfix.report.messaging;

import com.digitalfix.report.dto.WorkOrderEvent;
import com.digitalfix.report.entity.ReportOrder;
import com.digitalfix.report.entity.ProcessedKafkaEvent;

import com.digitalfix.report.repository.ReportOrderRepository;
import com.digitalfix.report.repository.ProcessedKafkaEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(
        prefix = "digitalfix.kafka",
        name = "enabled",
        havingValue = "true"
)
public class ReportKafkaConsumer {

    private static final Logger logger =
            LoggerFactory.getLogger(ReportKafkaConsumer.class);

    private final ReportOrderRepository orderRepository;
    private final ProcessedKafkaEventRepository eventRepository;
    private final JsonMapper jsonMapper;

    // CONSTRUCTOR
    public ReportKafkaConsumer(
            ReportOrderRepository orderRepository,
            ProcessedKafkaEventRepository eventRepository,
            JsonMapper jsonMapper) {

        this.orderRepository = orderRepository;
        this.eventRepository = eventRepository;
        this.jsonMapper = jsonMapper;
    }

    // RECIBIR EVENTOS DESDE KAFKA
    @KafkaListener(
            topics = "${digitalfix.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void recibirEvento(String mensaje) {

        // 1. Convertir el mensaje JSON
        WorkOrderEvent evento =
                jsonMapper.readValue(mensaje, WorkOrderEvent.class);

        // 2. Validar datos obligatorios
        if (evento.eventId() == null ||
                evento.orderId() == null ||
                evento.eventType() == null ||
                evento.eventType().isBlank() ||
                evento.status() == null ||
                evento.status().isBlank() ||
                evento.timestamp() == null) {

            throw new IllegalArgumentException(
                    "Evento de orden incompleto"
            );
        }

        String eventId = evento.eventId().toString();

        logger.info(
                "Procesando evento {} de la orden {}",
                eventId,
                evento.orderId()
        );

        // 3. Consultar si el evento ya fue procesado
        if (eventRepository.existsById(eventId)) {

            logger.info(
                    "El evento {} ya fue procesado. Se ignora.",
                    eventId
            );

            return;
        }

        // 4. Buscar la orden
        ReportOrder orden = orderRepository
                .findById(evento.orderId())
                .orElseGet(ReportOrder::new);

        // 5. Comprobar el orden cronologico
        boolean eventoAntiguo =
                orden.getLastEventAt() != null &&
                !evento.timestamp().isAfter(
                        orden.getLastEventAt()
                );

        if (!eventoAntiguo) {

            // 6. Actualizar identificador
            orden.setId(evento.orderId());

            // 7. Actualizar estado
            orden.setStatus(evento.status());

            // 8. Actualizar nombre del servicio
            if (evento.serviceName() != null) {
                orden.setServiceName(evento.serviceName());
            }

            // 9. Actualizar fecha de creacion
            if (evento.createdAt() != null) {
                orden.setCreatedAt(evento.createdAt());
            }

            // 10. Actualizar fecha de cierre
            if (evento.closedAt() != null) {
                orden.setClosedAt(evento.closedAt());
            }

            // 11. Registrar ultimo evento de la orden
            orden.setLastEventId(eventId);
            orden.setLastEventAt(evento.timestamp());

            // 12. Guardar los datos de la orden
            orderRepository.save(orden);

        } else {

            logger.info(
                    "Evento antiguo para la orden {}. No se actualiza.",
                    evento.orderId()
            );
        }

        // 13. Registrar el evento como procesado
        ProcessedKafkaEvent eventoProcesado =
                new ProcessedKafkaEvent(
                        eventId,
                        evento.orderId(),
                        LocalDateTime.now()
                );

        eventRepository.saveAndFlush(eventoProcesado);

        logger.info(
                "Evento {} registrado correctamente",
                eventId
        );
    }
}
