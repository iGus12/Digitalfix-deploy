
package com.digitalfix.report.messaging;

import com.digitalfix.report.dto.WorkOrderEvent;
import com.digitalfix.report.service.ReportEventService;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "digitalfix.kafka",
        name = "enabled",
        havingValue = "true"
)
public class ReportKafkaConsumer {

    private final ReportEventService reportEventService;

    public ReportKafkaConsumer(
            ReportEventService reportEventService) {

        this.reportEventService = reportEventService;
    }

    @KafkaListener(
            topics = "${digitalfix.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void recibirEvento(WorkOrderEvent evento) {

        reportEventService.procesarEvento(evento);
    }
}
