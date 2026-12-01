
package com.digitalfix.report.service;

import com.digitalfix.report.dto.KpiResponse;
import com.digitalfix.report.dto.TopServiceResponse;
import com.digitalfix.report.entity.ReportOrder;
import com.digitalfix.report.repository.ReportOrderRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReportServiceTest {

    private ReportOrderRepository repository;
    private ReportService reportService;

    @BeforeEach
    void configurar() {

        repository = mock(ReportOrderRepository.class);

        reportService = new ReportService(repository);
    }

    // PRUEBA 1: CALCULO DE INDICADORES
    @Test
    void debeCalcularIndicadoresCorrectamente() {

        LocalDateTime ahora = LocalDateTime.now();

        ReportOrder orden1 = new ReportOrder();
        orden1.setId(1L);
        orden1.setStatus("CREADA");
        orden1.setCreatedAt(ahora.minusHours(5));

        ReportOrder orden2 = new ReportOrder();
        orden2.setId(2L);
        orden2.setStatus("CERRADA");
        orden2.setCreatedAt(ahora.minusHours(4));
        orden2.setClosedAt(ahora.minusHours(2));

        when(repository.findByCreatedAtGreaterThanEqual(
                any(LocalDateTime.class)
        )).thenReturn(List.of(orden1, orden2));

        KpiResponse resultado =
                reportService.obtenerKpis("last24h");

        assertEquals(2L, resultado.totalOrdenes());
        assertEquals(1L, resultado.ordenesCreadas());
        assertEquals(1L, resultado.ordenesCerradas());

        assertNotNull(
                resultado.tiempoPromedioResolucionHoras()
        );

        assertEquals(
                2.0,
                resultado.tiempoPromedioResolucionHoras(),
                0.01
        );
    }

    // PRUEBA 2: SERVICIOS MAS SOLICITADOS
    @Test
    void debeObtenerServiciosMasSolicitados() {

        ReportOrder orden1 = new ReportOrder();
        orden1.setServiceName("Instalacion electrica");

        ReportOrder orden2 = new ReportOrder();
        orden2.setServiceName("Instalacion electrica");

        ReportOrder orden3 = new ReportOrder();
        orden3.setServiceName("Mantencion");

        when(repository.findByCreatedAtGreaterThanEqual(
                any(LocalDateTime.class)
        )).thenReturn(List.of(orden1, orden2, orden3));

        TopServiceResponse resultado =
                reportService.obtenerServiciosMasSolicitados("last7d");

        assertEquals(2, resultado.topServices().size());

        assertEquals(
                "Instalacion electrica",
                resultado.topServices().get(0).servicio()
        );

        assertEquals(
                2L,
                resultado.topServices().get(0).cantidad()
        );
    }

    // PRUEBA 3: PERIODO INVALIDO
    @Test
    void debeRechazarRangoInvalido() {

        assertThrows(
                ResponseStatusException.class,
                () -> reportService.obtenerKpis("ayer")
        );
    }

    // PRUEBA 4: SIN DATOS PARA TIEMPO DE RESOLUCION
    @Test
    void debeDevolverNullSiNoExistenOrdenesResueltas() {

        ReportOrder orden = new ReportOrder();
        orden.setId(1L);
        orden.setStatus("CREADA");
        orden.setCreatedAt(LocalDateTime.now());

        when(repository.findByCreatedAtGreaterThanEqual(
                any(LocalDateTime.class)
        )).thenReturn(List.of(orden));

        KpiResponse resultado =
                reportService.obtenerKpis("last24h");

        assertEquals(1L, resultado.totalOrdenes());

        assertNull(
                resultado.tiempoPromedioResolucionHoras()
        );
    }
}
