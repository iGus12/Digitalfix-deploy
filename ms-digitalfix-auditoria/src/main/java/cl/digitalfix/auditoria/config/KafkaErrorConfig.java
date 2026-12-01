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

    // Si el consumidor falla: reintenta N veces y despues manda el mensaje al topico DLT.
    // Los errores no recuperables (json malo, faltan datos) van directo al DLT sin reintentar.
    @Bean
    public DefaultErrorHandler manejadorErrores(KafkaTemplate<Object, Object> kafkaTemplate,
                                                @Value("${digitalfix.kafka.topico-dlt}") String dlt,
                                                @Value("${digitalfix.kafka.espera-ms}") long esperaMs,
                                                @Value("${digitalfix.kafka.reintentos}") long reintentos) {
        DeadLetterPublishingRecoverer enviarADlt = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (registro, error) -> new TopicPartition(dlt, registro.partition()));

        DefaultErrorHandler manejador = new DefaultErrorHandler(enviarADlt, new FixedBackOff(esperaMs, reintentos));
        manejador.addNotRetryableExceptions(ErrorNoRecuperableException.class);
        return manejador;
    }
}
