
package cl.digitalfix.auditoria.config;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.dto.WorkOrderEvent;
import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaErrorConfig {

    @Bean
    public KafkaTemplate<Object, Object> kafkaTemplate(
            @Value("${spring.kafka.bootstrap-servers}")
            String bootstrapServers) {

        Map<String, Object> propiedades = new HashMap<>();

        propiedades.put("bootstrap.servers", bootstrapServers);
        propiedades.put("acks", "all");
        propiedades.put("retries", 3);
        propiedades.put("enable.idempotence", true);
        propiedades.put("spring.json.add.type.headers", false);

        return new KafkaTemplate<>(
                new DefaultKafkaProducerFactory<>(
                        propiedades,

                        new DelegatingByTypeSerializer(
                                Map.of(
                                        String.class,
                                        new StringSerializer(),
                                        byte[].class,
                                        new ByteArraySerializer()
                                )
                        ),

                        new DelegatingByTypeSerializer(
                                Map.of(
                                        AuditoriaMensaje.class,
                                        new JsonSerializer<AuditoriaMensaje>(),
                                        WorkOrderEvent.class,
                                        new JsonSerializer<WorkOrderEvent>(),
                                        byte[].class,
                                        new ByteArraySerializer(),
                                        String.class,
                                        new StringSerializer()
                                )
                        )
                )
        );
    }

    @Bean
    public DefaultErrorHandler manejadorErrores(
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${digitalfix.kafka.espera-ms}") long esperaMs,
            @Value("${digitalfix.kafka.reintentos}") long reintentos) {

        // ENVIAR MENSAJES FALLIDOS AL DLT DEL TOPICO ORIGINAL
        DeadLetterPublishingRecoverer enviarADlt =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (registro, error) ->
                                new TopicPartition(
                                        registro.topic() + ".DLT",
                                        -1
                                )
                );

        // COMPROBAR PUBLICACION EN EL DLT
        enviarADlt.setFailIfSendResultIsError(true);

        // CONFIGURAR REINTENTOS
        FixedBackOff backOff =
                new FixedBackOff(esperaMs, reintentos);

        DefaultErrorHandler manejador =
                new DefaultErrorHandler(
                        enviarADlt,
                        backOff
                );

        // ERRORES NO RECUPERABLES SIN REINTENTOS
        manejador.addNotRetryableExceptions(
                ErrorNoRecuperableException.class
        );

        return manejador;
    }
}
