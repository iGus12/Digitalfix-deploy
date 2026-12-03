
package com.digitalfix.bff.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
@CrossOrigin(origins = {"http://localhost:5173", "https://digitalfix-app.duckdns.org"})
public class ReportProxyController {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${digitalfix.report.url:http://localhost:8084/api/report}")
    private String reportUrl;

    // OBTENER INDICADORES KPI
    @GetMapping("/kpis")
    public ResponseEntity<?> getKpis(
            @RequestHeader("Authorization") String token,
            @RequestParam Map<String, String> parametros) {

        return consultarReporte(
                "/kpis",
                token,
                parametros
        );
    }

    // OBTENER SERVICIOS MAS SOLICITADOS
    @GetMapping("/top-services")
    public ResponseEntity<?> getTopServices(
            @RequestHeader("Authorization") String token,
            @RequestParam Map<String, String> parametros) {

        return consultarReporte(
                "/top-services",
                token,
                parametros
        );
    }

    // CONSULTAR MICROSERVICIO DE REPORTERIA
    private ResponseEntity<?> consultarReporte(
            String endpoint,
            String token,
            Map<String, String> parametros) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        UriComponentsBuilder builder =
                UriComponentsBuilder.fromUriString(
                        reportUrl + endpoint
                );

        parametros.forEach(
                (nombre, valor) ->
                        builder.queryParam(nombre, valor)
        );

        URI uri = builder.build().encode().toUri();

        try {

            return restTemplate.exchange(
                    uri,
                    HttpMethod.GET,
                    entity,
                    Object.class
            );

        } catch (HttpStatusCodeException e) {

            return ResponseEntity
                    .status(e.getStatusCode())
                    .body(e.getResponseBodyAsString());
        }
    }
}
