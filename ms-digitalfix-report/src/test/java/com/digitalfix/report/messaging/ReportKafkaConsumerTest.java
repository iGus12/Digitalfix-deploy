
package com.digitalfix.report.messaging;

import com.digitalfix.report.dto.WorkOrderEvent;
import com.digitalfix.report.entity.ReportOrder;
import com.digitalfix.report.entity.ProcessedKafkaEvent;

import com.digitalfix.report.repository.ReportOrderRepository;
import com.digitalfix.report.repository.ProcessedKafkaEventRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReportKafkaConsumerTest {

    private ReportOrderRepository orderRepository;
    private ProcessedKafkaEventRepository eventRepository;
    private JsonMapper jsonMapper;

    private ReportKafkaConsumer consumer;

    @BeforeEach
    void configurar() {

        orderRepository = mock(ReportOrderRepository.class);

        eventRepository = mock(ProcessedKafkaEventRepository.class);

        jsonMapper = mock(JsonMapper.class);

        consumer = new ReportKafkaConsumer(
                orderRepository,
                eventRepository,
                jsonMapper
        );
    }

    // PRUEBA 1: GUARDAR UNA ORDEN NUEVA
    @Test
    void debeGuardarUnaOrdenNueva() {

        UUID eventId = UUID.randomUUID();
        LocalDateTime ahora = LocalDateTime.now();

        WorkOrderEvent evento = new WorkOrderEvent(
                eventId,
                "ORDER_CREATED",
                1L,
                "Mantencion electrica",
                "CREADA",
                ahora,
                null,
                ahora,
                "usuario-prueba",
                "CLIENTE"
        );

        when(jsonMapper.readValue(
                anyString(),
                eq(WorkOrderEvent.class)
        )).thenReturn(evento);

        when(eventRepository.existsById(eventId.toString()))
                .thenReturn(false);

        when(orderRepository.findById(1L))
                .thenReturn(Optional.empty());

        consumer.recibirEvento("{}");

        verify(orderRepository, times(1))
                .save(any(ReportOrder.class));

        verify(eventRepository, times(1))
                .saveAndFlush(any(ProcessedKafkaEvent.class));
    }

    // PRUEBA 2: IGNORAR UN EVENTO REPETIDO
    @Test
    void debeIgnorarUnEventoRepetido() {

        UUID eventId = UUID.randomUUID();
        LocalDateTime ahora = LocalDateTime.now();

        WorkOrderEvent evento = new WorkOrderEvent(
                eventId,
                "ORDER_STATUS_UPDATED",
                2L,
                "Instalacion",
                "ASIGNADA",
                ahora.minusHours(2),
                null,
                ahora,
                "usuario-prueba",
                "SUPERVISOR"
        );

        when(jsonMapper.readValue(
                anyString(),
                eq(WorkOrderEvent.class)
        )).thenReturn(evento);

        when(eventRepository.existsById(eventId.toString()))
                .thenReturn(true);

        consumer.recibirEvento("{}");

        verify(orderRepository, never())
                .save(any(ReportOrder.class));

        verify(eventRepository, never())
                .saveAndFlush(any(ProcessedKafkaEvent.class));
    }

    // PRUEBA 3: IGNORAR UN EVENTO ANTIGUO
    @Test
    void debeIgnorarUnEventoAntiguo() {

        UUID eventId = UUID.randomUUID();
        LocalDateTime ahora = LocalDateTime.now();

        WorkOrderEvent evento = new WorkOrderEvent(
                eventId,
                "ORDER_STATUS_UPDATED",
                3L,
                "Mantencion",
                "ASIGNADA",
                ahora.minusHours(5),
                null,
                ahora.minusHours(2),
                "usuario-prueba",
                "SUPERVISOR"
        );

        ReportOrder ordenExistente = new ReportOrder();
        ordenExistente.setId(3L);
        ordenExistente.setStatus("CERRADA");
        ordenExistente.setLastEventAt(ahora);

        when(jsonMapper.readValue(
                anyString(),
                eq(WorkOrderEvent.class)
        )).thenReturn(evento);

        when(eventRepository.existsById(eventId.toString()))
                .thenReturn(false);

        when(orderRepository.findById(3L))
                .thenReturn(Optional.of(ordenExistente));

        consumer.recibirEvento("{}");

        // No modificar la orden
        verify(orderRepository, never())
                .save(any(ReportOrder.class));

        // Registrar el evento como procesado
        verify(eventRepository, times(1))
                .saveAndFlush(any(ProcessedKafkaEvent.class));

        assertEquals(
                "CERRADA",
                ordenExistente.getStatus()
        );
    }

    // PRUEBA 4: RECHAZAR EVENTO INCOMPLETO
    @Test
    void debeRechazarEventoIncompleto() {

        WorkOrderEvent evento = new WorkOrderEvent(
                null,
                "ORDER_CREATED",
                null,
                null,
                "CREADA",
                null,
                null,
                LocalDateTime.now(),
                "usuario-prueba",
                "CLIENTE"
        );

        when(jsonMapper.readValue(
                anyString(),
                eq(WorkOrderEvent.class)
        )).thenReturn(evento);

        assertThrows(
                IllegalArgumentException.class,
                () -> consumer.recibirEvento("{}")
        );

        verify(orderRepository, never())
                .save(any(ReportOrder.class));

        verify(eventRepository, never())
                .saveAndFlush(any(ProcessedKafkaEvent.class));
    }
}
