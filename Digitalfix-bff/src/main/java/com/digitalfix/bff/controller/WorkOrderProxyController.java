
package com.digitalfix.bff.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpStatusCodeException;

@RestController
@RequestMapping("/api/workorders")
@CrossOrigin(origins = {"http://localhost:5173", "https://digitalfix-app.duckdns.org"})
public class WorkOrderProxyController {

    @Autowired
    private RestTemplate restTemplate;

    @Value("${digitalfix.workorders.url:http://localhost:8082/api/workorders}")
    private String WORKORDERS_URL;

    // OBTENER TODAS LAS ORDENES
    @GetMapping
    public ResponseEntity<?> getAllOrders(
            @RequestHeader("Authorization") String token) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {

            ResponseEntity<Object> response = restTemplate.exchange(
                    WORKORDERS_URL,
                    HttpMethod.GET,
                    entity,
                    Object.class
            );

            return response;

        } catch (HttpStatusCodeException e) {

            return ResponseEntity
                    .status(e.getStatusCode())
                    .body(e.getResponseBodyAsString());
        }
    }

    // CREAR ORDEN DE TRABAJO
    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestBody Object order,
            @RequestHeader("Authorization") String token) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Object> entity =
                new HttpEntity<>(order, headers);

        try {

            ResponseEntity<Object> response = restTemplate.exchange(
                    WORKORDERS_URL,
                    HttpMethod.POST,
                    entity,
                    Object.class
            );

            return response;

        } catch (HttpStatusCodeException e) {

            return ResponseEntity
                    .status(e.getStatusCode())
                    .body(e.getResponseBodyAsString());
        }
    }

    // ACTUALIZAR ESTADO DE UNA ORDEN
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody Object statusUpdate,
            @RequestHeader("Authorization") String token) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Object> entity =
                new HttpEntity<>(statusUpdate, headers);

        try {

            restTemplate.exchange(
                    WORKORDERS_URL + "/" + id + "/status",
                    HttpMethod.PUT,
                    entity,
                    String.class
            );

            return ResponseEntity.ok()
                    .body("Estado de la orden actualizado vía BFF");

        } catch (HttpStatusCodeException e) {

            return ResponseEntity
                    .status(e.getStatusCode())
                    .body(e.getResponseBodyAsString());
        }
    }
}
