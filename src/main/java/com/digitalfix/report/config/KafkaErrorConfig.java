
package com.digitalfix.report.config;

import org.apache.kafka.common.TopicPartition;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(
        prefix = "digitalfix.kafka",
        name = "enabled",
        havingValue = "true"
)
public class KafkaErrorConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${digitalfix.kafka.dlt-topic}")
            String deadLetterTopic) {

        // Enviar mensajes fallidos al topico DLT
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        deadLetterTopic,
                                        -1
                                )
                );

        // Esperar 1 segundo entre reintentos
        // Realizar hasta 2 reintentos adicionales
        FixedBackOff backOff =
                new FixedBackOff(1000L, 2L);

        // Configurar el manejo de errores
        return new DefaultErrorHandler(
                recoverer,
                backOff
        );
    }
}
