
package com.digitalfix.report.service;

import com.digitalfix.report.dto.KpiResponse;
import com.digitalfix.report.dto.TopServiceResponse;
import com.digitalfix.report.entity.ReportOrder;
import com.digitalfix.report.repository.ReportOrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final ReportOrderRepository reportOrderRepository;

    private static final Set<String> RANGOS_VALIDOS =
            Set.of("last24h", "last7d", "last30d");

    public ReportService(ReportOrderRepository reportOrderRepository) {
        this.reportOrderRepository = reportOrderRepository;
    }

    // OBTENER INDICADORES DE ORDENES
    public KpiResponse obtenerKpis(String range) {

        LocalDateTime fechaInicio = obtenerFechaInicio(range);

        List<ReportOrder> ordenes =
                reportOrderRepository.findByCreatedAtGreaterThanEqual(
                        fechaInicio
                );

        long totalOrdenes = ordenes.size();

        long ordenesCreadas =
                contarPorEstado(ordenes, "CREADA");

        long ordenesAsignadas =
                contarPorEstado(ordenes, "ASIGNADA");

        long ordenesEnDesplazamiento =
                contarPorEstado(ordenes, "EN_DESPLAZAMIENTO");

        long ordenesEnEjecucion =
                contarPorEstado(ordenes, "EN_EJECUCION");

        long ordenesCerradas =
                contarPorEstado(ordenes, "CERRADA");

        long ordenesCanceladas =
                contarPorEstado(ordenes, "CANCELADA");

        // Calcular tiempo promedio de resolucion
        var promedioMinutos = ordenes.stream()
                .filter(orden -> orden.getCreatedAt() != null)
                .filter(orden -> orden.getClosedAt() != null)
                .filter(orden -> !orden.getClosedAt()
                        .isBefore(orden.getCreatedAt()))
                .mapToLong(orden -> Duration.between(
                        orden.getCreatedAt(),
                        orden.getClosedAt()
                ).toMinutes())
                .average();

        // Null significa que no existen datos suficientes
        Double tiempoPromedioHoras = promedioMinutos.isPresent()
                ? Math.round(
                        (promedioMinutos.getAsDouble() / 60.0) * 100.0
                  ) / 100.0
                : null;

        return new KpiResponse(
                range,
                totalOrdenes,
                ordenesCreadas,
                ordenesAsignadas,
                ordenesEnDesplazamiento,
                ordenesEnEjecucion,
                ordenesCerradas,
                ordenesCanceladas,
                tiempoPromedioHoras
        );
    }

    // OBTENER SERVICIOS MAS SOLICITADOS
    public TopServiceResponse obtenerServiciosMasSolicitados(
            String range) {

        LocalDateTime fechaInicio = obtenerFechaInicio(range);

        List<ReportOrder> ordenes =
                reportOrderRepository.findByCreatedAtGreaterThanEqual(
                        fechaInicio
                );

        Map<String, Long> servicios = ordenes.stream()
                .map(ReportOrder::getServiceName)
                .filter(nombre ->
                        nombre != null && !nombre.isBlank()
                )
                .collect(Collectors.groupingBy(
                        nombre -> nombre,
                        Collectors.counting()
                ));

        List<TopServiceResponse.ServiceCount> topServicios =
                servicios.entrySet()
                        .stream()
                        .sorted(
                                Map.Entry
                                        .<String, Long>comparingByValue()
                                        .reversed()
                        )
                        .limit(5)
                        .map(entrada ->
                                new TopServiceResponse.ServiceCount(
                                        entrada.getKey(),
                                        entrada.getValue()
                                )
                        )
                        .toList();

        return new TopServiceResponse(
                range,
                topServicios
        );
    }

    // CONTAR ORDENES SEGUN SU ESTADO
    private long contarPorEstado(
            List<ReportOrder> ordenes,
            String estado) {

        return ordenes.stream()
                .filter(orden ->
                        estado.equalsIgnoreCase(
                                orden.getStatus()
                        )
                )
                .count();
    }

    // OBTENER LA FECHA DE INICIO SEGUN EL RANGO
    private LocalDateTime obtenerFechaInicio(String range) {

        if (!RANGOS_VALIDOS.contains(range)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Rango no valido. Use last24h, last7d o last30d"
            );
        }

        LocalDateTime ahora = LocalDateTime.now();

        return switch (range) {

            case "last24h" -> ahora.minusHours(24);

            case "last7d" -> ahora.minusDays(7);

            case "last30d" -> ahora.minusDays(30);

            default -> throw new IllegalArgumentException(
                    "Rango no reconocido"
            );
        };
    }
}
