package cl.digitalfix.auditoria.consumidor;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;
import cl.digitalfix.auditoria.servicio.AuditoriaService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ConsumidorAuditoria {

    private static final Logger log = LoggerFactory.getLogger(ConsumidorAuditoria.class);

    private final ObjectMapper mapper;
    private final AuditoriaService service;

    public ConsumidorAuditoria(ObjectMapper mapper, AuditoriaService service) {
        this.mapper = mapper;
        this.service = service;
    }

    @KafkaListener(
            topics = {"${digitalfix.kafka.topico-eventos}", "${digitalfix.kafka.topico-timeline}"},
            groupId = "${digitalfix.kafka.grupo}")
    public void recibir(ConsumerRecord<String, String> registro) {
        log.info("[kafka] topico={} particion={} offset={} clave={}",
                registro.topic(), registro.partition(), registro.offset(), registro.key());

        if (registro.value() == null) {
            log.warn("[kafka] mensaje sin contenido, se ignora");
            return;
        }

        AuditoriaMensaje datos;
        try {
            datos = mapper.readValue(registro.value(), AuditoriaMensaje.class);
        } catch (JsonProcessingException e) {
            throw new ErrorNoRecuperableException("json invalido", e);
        }

        service.registrar(datos);
    }
}
