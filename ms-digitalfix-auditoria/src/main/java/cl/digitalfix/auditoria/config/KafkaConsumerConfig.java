
package cl.digitalfix.auditoria.config;

import cl.digitalfix.auditoria.dto.AuditoriaMensaje;
import cl.digitalfix.auditoria.dto.WorkOrderEvent;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private Map<String, Object> propiedadesConsumidor() {

        Map<String, Object> propiedades = new HashMap<>();

        propiedades.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        propiedades.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        propiedades.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        return propiedades;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, WorkOrderEvent>
            workOrderKafkaListenerFactory(
                    DefaultErrorHandler manejadorErrores) {

        JsonDeserializer<WorkOrderEvent> deserializador =
                new JsonDeserializer<>(
                        WorkOrderEvent.class,
                        false
                );

        deserializador.addTrustedPackages(
                "cl.digitalfix.auditoria.dto"
        );

        var consumerFactory =
                new DefaultKafkaConsumerFactory<>(
                        propiedadesConsumidor(),
                        new StringDeserializer(),
                        new ErrorHandlingDeserializer<>(
                                deserializador
                        )
                );

        var factory =
                new ConcurrentKafkaListenerContainerFactory
                        <String, WorkOrderEvent>();

        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(manejadorErrores);
        factory.setConcurrency(3);

        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, AuditoriaMensaje>
            auditoriaKafkaListenerFactory(
                    DefaultErrorHandler manejadorErrores) {

        JsonDeserializer<AuditoriaMensaje> deserializador =
                new JsonDeserializer<>(
                        AuditoriaMensaje.class,
                        false
                );

        deserializador.addTrustedPackages(
                "cl.digitalfix.auditoria.dto"
        );

        var consumerFactory =
                new DefaultKafkaConsumerFactory<>(
                        propiedadesConsumidor(),
                        new StringDeserializer(),
                        new ErrorHandlingDeserializer<>(
                                deserializador
                        )
                );

        var factory =
                new ConcurrentKafkaListenerContainerFactory
                        <String, AuditoriaMensaje>();

        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(manejadorErrores);
        factory.setConcurrency(3);

        return factory;
    }
}
