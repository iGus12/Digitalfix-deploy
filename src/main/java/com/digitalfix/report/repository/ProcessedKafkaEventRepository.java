
package com.digitalfix.report.repository;

import com.digitalfix.report.entity.ProcessedKafkaEvent;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedKafkaEventRepository
        extends JpaRepository<ProcessedKafkaEvent, String> {
}
