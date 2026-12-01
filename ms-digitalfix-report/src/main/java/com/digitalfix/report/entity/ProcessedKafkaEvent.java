
package com.digitalfix.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "REPORT_PROCESSED_EVENTS")
public class ProcessedKafkaEvent {

    @Id
    @Column(name = "EVENT_ID", length = 36)
    private String eventId;

    @Column(name = "ORDER_ID", nullable = false)
    private Long orderId;

    @Column(name = "PROCESSED_AT", nullable = false)
    private LocalDateTime processedAt;

    public ProcessedKafkaEvent() {
    }

    public ProcessedKafkaEvent(
            String eventId,
            Long orderId,
            LocalDateTime processedAt) {

        this.eventId = eventId;
        this.orderId = orderId;
        this.processedAt = processedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
