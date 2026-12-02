
package cl.digitalfix.auditoria.config;

import cl.digitalfix.auditoria.excepcion.ErrorNoRecuperableException;

import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorConfig {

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
                                        registro.partition()
                                )
                );

        // COMPROBAR QUE EL MENSAJE FUE PUBLICADO EN EL DLT
        enviarADlt.setFailIfSendResultIsError(true);

        // CONFIGURAR REINTENTOS
        FixedBackOff backOff =
                new FixedBackOff(esperaMs, reintentos);

        DefaultErrorHandler manejador =
                new DefaultErrorHandler(
                        enviarADlt,
                        backOff
                );

        // ERRORES NO RECUPERABLES VAN DIRECTAMENTE AL DLT
        manejador.addNotRetryableExceptions(
                ErrorNoRecuperableException.class
        );

        return manejador;
    }
}
