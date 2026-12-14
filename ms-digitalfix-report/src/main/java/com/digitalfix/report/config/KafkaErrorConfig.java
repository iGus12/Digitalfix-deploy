
package com.digitalfix.report.config;

import com.digitalfix.report.dto.WorkOrderEvent;

import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;
import java.util.HashMap;

@Configuration
@ConditionalOnProperty(
        prefix = "digitalfix.kafka",
        name = "enabled",
        havingValue = "true"
)
public class KafkaErrorConfig {

    @Bean
    public KafkaTemplate<Object, Object> kafkaTemplate(
            @Value("${spring.kafka.bootstrap-servers}")
            String bootstrapServers) {

        Map<String, Object> properties = new HashMap<>();

        properties.put(
                "bootstrap.servers",
                bootstrapServers
        );

        properties.put("acks", "all");
        properties.put("retries", 3);
        properties.put("enable.idempotence", true);
        properties.put("spring.json.add.type.headers", false);

        return new KafkaTemplate<>(
                new DefaultKafkaProducerFactory<>(
                        properties,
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
                                        WorkOrderEvent.class,
                                        new JacksonJsonSerializer<WorkOrderEvent>(),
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
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${digitalfix.kafka.dlt-topic}")
            String deadLetterTopic) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        deadLetterTopic,
                                        -1
                                )
                );

        recoverer.setFailIfSendResultIsError(true);

        FixedBackOff backOff =
                new FixedBackOff(1000L, 2L);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(
                        recoverer,
                        backOff
                );

        // Los eventos invalidos no deben reintentarse
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class
        );

        return errorHandler;
    }
}
