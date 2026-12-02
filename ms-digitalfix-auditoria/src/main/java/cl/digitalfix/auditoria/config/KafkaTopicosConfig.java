
package cl.digitalfix.auditoria.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicosConfig {

    @Value("${digitalfix.kafka.particiones}")
    private int particiones;

    @Value("${digitalfix.kafka.replicas}")
    private int replicas;

    // TOPICO DE EVENTOS DE ORDENES DE TRABAJO
    @Bean
    public NewTopic topicoEventos(
            @Value("${digitalfix.kafka.topico-eventos}") String nombre,
            @Value("${digitalfix.kafka.retencion-eventos-dias}") int dias) {

        return crear(
                nombre,
                dias,
                TopicConfig.CLEANUP_POLICY_DELETE
        );
    }

    // TOPICO DE HISTORIAL DE AUDITORIA
    @Bean
    public NewTopic topicoTimeline(
            @Value("${digitalfix.kafka.topico-timeline}") String nombre,
            @Value("${digitalfix.kafka.retencion-timeline-dias}") int dias) {

        return crear(
                nombre,
                dias,
                TopicConfig.CLEANUP_POLICY_COMPACT
                        + ","
                        + TopicConfig.CLEANUP_POLICY_DELETE
        );
    }

    // TOPICO DLT DE EVENTOS DE WORKORDERS
    @Bean
    public NewTopic topicoDlt(
            @Value("${digitalfix.kafka.topico-dlt}") String nombre,
            @Value("${digitalfix.kafka.retencion-dlt-dias}") int dias) {

        return crear(
                nombre,
                dias,
                TopicConfig.CLEANUP_POLICY_DELETE
        );
    }

    // TOPICO DLT DE AUDITORIA
    @Bean
    public NewTopic topicoTimelineDlt(
            @Value("${digitalfix.kafka.topico-timeline}") String nombre,
            @Value("${digitalfix.kafka.retencion-dlt-dias}") int dias) {

        return crear(
                nombre + ".DLT",
                dias,
                TopicConfig.CLEANUP_POLICY_DELETE
        );
    }

    // CONFIGURACION GENERAL DE LOS TOPICOS
    private NewTopic crear(
            String nombre,
            int dias,
            String politica) {

        long retencionMs = dias * 24L * 60 * 60 * 1000;

        return TopicBuilder.name(nombre)
                .partitions(particiones)
                .replicas(replicas)
                .config(
                        TopicConfig.CLEANUP_POLICY_CONFIG,
                        politica
                )
                .config(
                        TopicConfig.RETENTION_MS_CONFIG,
                        String.valueOf(retencionMs)
                )
                .build();
    }
}
