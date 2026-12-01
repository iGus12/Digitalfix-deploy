
package com.digitalfix.report.controller;

import com.digitalfix.report.dto.KpiResponse;
import com.digitalfix.report.dto.TopServiceResponse;
import com.digitalfix.report.service.ReportService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/report")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // CONSULTAR INDICADORES
    @GetMapping("/kpis")
    public ResponseEntity<KpiResponse> obtenerKpis(
            @RequestParam(defaultValue = "last24h") String range) {

        KpiResponse resultado =
                reportService.obtenerKpis(range);

        return ResponseEntity.ok(resultado);
    }

    // CONSULTAR SERVICIOS MAS SOLICITADOS
    @GetMapping("/top-services")
    public ResponseEntity<TopServiceResponse> obtenerServiciosMasSolicitados(
            @RequestParam(defaultValue = "last7d") String range) {

        TopServiceResponse resultado =
                reportService.obtenerServiciosMasSolicitados(range);

        return ResponseEntity.ok(resultado);
    }
}
