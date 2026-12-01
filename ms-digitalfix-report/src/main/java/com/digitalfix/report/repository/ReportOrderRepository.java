
package com.digitalfix.report.repository;

import com.digitalfix.report.entity.ReportOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReportOrderRepository
        extends JpaRepository<ReportOrder, Long> {

    // Buscar ordenes creadas dentro de un periodo
    List<ReportOrder> findByCreatedAtGreaterThanEqual(
            LocalDateTime fechaInicio
    );

    // Buscar ordenes segun su estado
    List<ReportOrder> findByStatus(String status);

    // Contar ordenes segun su estado
    long countByStatus(String status);

    // Buscar ordenes cerradas dentro de un periodo
    List<ReportOrder> findByClosedAtGreaterThanEqual(
            LocalDateTime fechaInicio
    );
}
