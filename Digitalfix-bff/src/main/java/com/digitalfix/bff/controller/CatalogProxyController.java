
package com.digitalfix.bff.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api/catalog")
public class CatalogProxyController {

    private final RestTemplate restTemplate;
    private final String catalogUrl;

    public CatalogProxyController(
            RestTemplate restTemplate,
            @Value("${digitalfix.catalog.url}") String catalogUrl) {

        this.restTemplate = restTemplate;
        this.catalogUrl = catalogUrl;
    }

    // CONSTRUIR CABECERAS Y REENVIAR TOKEN JWT
    private HttpHeaders buildHeaders(String authHeader) {

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_JSON);

        if (authHeader != null && !authHeader.isBlank()) {
            headers.set("Authorization", authHeader);
        }

        return headers;
    }

    // OBTENER SERVICIOS DEL CATALOGO
    @GetMapping("/services")
    public ResponseEntity<?> getCatalogServices(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authHeader) {

        return ejecutarPeticion(
                catalogUrl,
                HttpMethod.GET,
                null,
                authHeader
        );
    }

    // CREAR SERVICIO
    @PostMapping("/services")
    public ResponseEntity<?> createCatalogService(
            @RequestBody Object item,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authHeader) {

        return ejecutarPeticion(
                catalogUrl,
                HttpMethod.POST,
                item,
                authHeader
        );
    }

    // ACTUALIZAR SERVICIO
    @PutMapping("/services/{id}")
    public ResponseEntity<?> updateCatalogService(
            @PathVariable Long id,
            @RequestBody Object item,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authHeader) {

        ResponseEntity<?> respuesta = ejecutarPeticion(
                catalogUrl + "/" + id,
                HttpMethod.PUT,
                item,
                authHeader
        );

        if (respuesta.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.ok(
                    "Repuesto actualizado vía BFF"
            );
        }

        return respuesta;
    }

    // ELIMINAR SERVICIO
    @DeleteMapping("/services/{id}")
    public ResponseEntity<?> deleteCatalogService(
            @PathVariable Long id,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authHeader) {

        ResponseEntity<?> respuesta = ejecutarPeticion(
                catalogUrl + "/" + id,
                HttpMethod.DELETE,
                null,
                authHeader
        );

        if (respuesta.getStatusCode().is2xxSuccessful()) {
            return ResponseEntity.ok(
                    "Repuesto eliminado vía BFF"
            );
        }

        return respuesta;
    }

    // EJECUTAR PETICIONES HACIA CATALOG
    private ResponseEntity<?> ejecutarPeticion(
            String url,
            HttpMethod metodo,
            Object body,
            String authHeader) {

        HttpEntity<Object> entidad = new HttpEntity<>(
                body,
                buildHeaders(authHeader)
        );

        try {

            return restTemplate.exchange(
                    url,
                    metodo,
                    entidad,
                    Object.class
            );

        } catch (HttpStatusCodeException error) {

            return ResponseEntity
                    .status(error.getStatusCode())
                    .body(error.getResponseBodyAsString());
        }
    }
}
