package com.digitalfix.bff.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@RestController
@CrossOrigin(origins = {"http://localhost:5173", "https://digitalfix-app.duckdns.org"})
@RequestMapping("/api/catalog")
public class CatalogProxyController {

    @Autowired
    private RestTemplate restTemplate;

    private final String CATALOG_URL = "http://ms-catalog:8081/api/catalog/services";

    private HttpHeaders buildHeaders(String authHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (authHeader != null && !authHeader.isBlank()) {
            headers.set("Authorization", authHeader);
        }
        return headers;
    }

    @GetMapping("/services")
    public ResponseEntity<?> getCatalogServices(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            HttpEntity<Void> entity = new HttpEntity<>(buildHeaders(authHeader));
            ResponseEntity<Object> response = restTemplate.exchange(
                    CATALOG_URL, HttpMethod.GET, entity, Object.class);
            return ResponseEntity.ok(response.getBody());
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }

    @PostMapping("/services")
    public ResponseEntity<?> createCatalogService(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Object item) {
        try {
            HttpEntity<Object> entity = new HttpEntity<>(item, buildHeaders(authHeader));
            ResponseEntity<Object> response = restTemplate.exchange(
                    CATALOG_URL, HttpMethod.POST, entity, Object.class);
            return ResponseEntity.ok(response.getBody());
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<?> updateCatalogService(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Object item) {
        try {
            HttpEntity<Object> entity = new HttpEntity<>(item, buildHeaders(authHeader));
            restTemplate.exchange(
                    CATALOG_URL + "/" + id, HttpMethod.PUT, entity, Object.class);
            return ResponseEntity.ok().body("Repuesto actualizado vía BFF");
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<?> deleteCatalogService(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            HttpEntity<Void> entity = new HttpEntity<>(buildHeaders(authHeader));
            restTemplate.exchange(
                    CATALOG_URL + "/" + id, HttpMethod.DELETE, entity, Object.class);
            return ResponseEntity.ok().body("Repuesto eliminado vía BFF");
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }
}