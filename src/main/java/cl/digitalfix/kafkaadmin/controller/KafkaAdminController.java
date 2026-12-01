package cl.digitalfix.kafkaadmin.controller;

import cl.digitalfix.kafkaadmin.dto.TopicRequestDTO;
import cl.digitalfix.kafkaadmin.service.KafkaAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/kafka-admin")
@RequiredArgsConstructor
public class KafkaAdminController {

    private final KafkaAdminService kafkaAdminService;

    @PostMapping("/topics")
    public ResponseEntity<String> createTopic(@RequestBody TopicRequestDTO request) {
        try {
            kafkaAdminService.createTopic(request);
            return ResponseEntity.ok("Tópico creado: " + request.getName());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al crear tópico: " + e.getMessage());
        }
    }

    @PostMapping("/topics/init-digitalfix")
    public ResponseEntity<String> initTopology(@RequestParam(defaultValue = "1") short replicas) {
        try {
            kafkaAdminService.initDigitalFixTopology(replicas);
            return ResponseEntity.ok("Topología DigitalFix inicializada correctamente.");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error inicializando topología: " + e.getMessage());
        }
    }

    @GetMapping("/topics")
    public ResponseEntity<?> listTopics() {
        try {
            return ResponseEntity.ok(kafkaAdminService.listTopics());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }

    @GetMapping("/topics/{name}")
    public ResponseEntity<?> describeTopic(@PathVariable String name) {
        try {
            return ResponseEntity.ok(kafkaAdminService.describeTopic(name));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/topics/{name}/config")
    public ResponseEntity<String> updateConfig(@PathVariable String name, @RequestBody Map<String, String> configs) {
        try {
            kafkaAdminService.updateTopicConfig(name, configs);
            return ResponseEntity.ok("Configuración actualizada para: " + name);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error actualizando config: " + e.getMessage());
        }
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<String> deleteTopic(@PathVariable String name) {
        try {
            kafkaAdminService.deleteTopic(name);
            return ResponseEntity.ok("Tópico eliminado: " + name);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error eliminando tópico: " + e.getMessage());
        }
    }

    @GetMapping("/consumer-groups")
    public ResponseEntity<?> listConsumerGroups() {
        try {
            return ResponseEntity.ok(kafkaAdminService.listConsumerGroups());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}