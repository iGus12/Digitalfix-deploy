
package com.digitalfix.report.service;

import com.digitalfix.report.dto.WorkOrderEvent;
import com.digitalfix.report.entity.ReportOrder;
import com.digitalfix.report.entity.ProcessedKafkaEvent;
import com.digitalfix.report.repository.ReportOrderRepository;
import com.digitalfix.report.repository.ProcessedKafkaEventRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReportEventService {

    private static final Logger logger =
            LoggerFactory.getLogger(ReportEventService.class);

    private final ReportOrderRepository orderRepository;
    private final ProcessedKafkaEventRepository eventRepository;

    public ReportEventService(
            ReportOrderRepository orderRepository,
            ProcessedKafkaEventRepository eventRepository) {

        this.orderRepository = orderRepository;
        this.eventRepository = eventRepository;
    }

    @Transactional
    public void procesarEvento(WorkOrderEvent evento) {

        // Validar datos obligatorios
        if (evento == null ||
                evento.eventId() == null ||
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

        // Evitar procesamiento de eventos duplicados
        if (eventRepository.existsById(eventId)) {

            logger.info(
                    "El evento {} ya fue procesado. Se ignora.",
                    eventId
            );

            return;
        }

        // Buscar la orden
        ReportOrder orden = orderRepository
                .findById(evento.orderId())
                .orElseGet(ReportOrder::new);

        // Comprobar el orden cronologico
        boolean eventoAntiguo =
                orden.getLastEventAt() != null &&
                !evento.timestamp().isAfter(
                        orden.getLastEventAt()
                );

        if (!eventoAntiguo) {

            orden.setId(evento.orderId());
            orden.setStatus(evento.status());

            if (evento.serviceName() != null) {
                orden.setServiceName(evento.serviceName());
            }

            if (evento.createdAt() != null) {
                orden.setCreatedAt(evento.createdAt());
            }

            if (evento.closedAt() != null) {
                orden.setClosedAt(evento.closedAt());
            }

            orden.setLastEventId(eventId);
            orden.setLastEventAt(evento.timestamp());

            orderRepository.save(orden);

        } else {

            logger.info(
                    "Evento antiguo para la orden {}. No se actualiza.",
                    evento.orderId()
            );
        }

        // Registrar el evento como procesado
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
