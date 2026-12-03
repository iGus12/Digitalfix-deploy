
package com.digitalfix.bff.controller;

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
@RequestMapping("/api/audit")
@CrossOrigin(origins = {"http://localhost:5173", "https://digitalfix-app.duckdns.org"})
public class AuditProxyController {

    private final RestTemplate restTemplate;

    @Value("${digitalfix.audit.url:http://localhost:8087/api/audit}")
    private String auditUrl;

    public AuditProxyController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    // CONSULTAR EVENTOS DE AUDITORIA
    @GetMapping("/eventos")
    public ResponseEntity<?> listarEventos(
            @RequestHeader("Authorization") String token,
            @RequestParam Map<String, String> parametros) {

        UriComponentsBuilder builder =
                UriComponentsBuilder.fromUriString(
                        auditUrl + "/eventos"
                );

        parametros.forEach(
                (nombre, valor) ->
                        builder.queryParam(nombre, valor)
        );

        URI uri = builder.build().encode().toUri();

        return consultarAuditoria(uri, token);
    }

    // CONSULTAR HISTORIAL DE UNA ORDEN
    @GetMapping("/ordenes/{ordenId}/timeline")
    public ResponseEntity<?> obtenerTimeline(
            @PathVariable String ordenId,
            @RequestHeader("Authorization") String token) {

        URI uri = UriComponentsBuilder
                .fromUriString(auditUrl)
                .pathSegment("ordenes", "{ordenId}", "timeline")
                .encode()
                .buildAndExpand(ordenId)
                .toUri();

        return consultarAuditoria(uri, token);
    }

    // ENVIAR SOLICITUD AL MICROSERVICIO DE AUDITORIA
    private ResponseEntity<?> consultarAuditoria(
            URI uri,
            String token) {

        HttpHeaders headers = new HttpHeaders();

        headers.set("Authorization", token);

        HttpEntity<Void> entity =
                new HttpEntity<>(headers);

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
