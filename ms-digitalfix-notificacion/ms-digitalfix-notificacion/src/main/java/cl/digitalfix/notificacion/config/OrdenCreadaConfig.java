
package cl.digitalfix.notificacion.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrdenCreadaConfig {

    private final MensajesProperties propiedades;

    public OrdenCreadaConfig(MensajesProperties propiedades) {
        this.propiedades = propiedades;
    }

    // Cola principal para eventos OrdenCreada
    @Bean
    public Queue colaOrdenCreada() {
        return QueueBuilder
                .durable(propiedades.getColas().getOrdenCreada())
                .deadLetterExchange(
                        propiedades.getExchanges().getDeadLetter()
                )
                .deadLetterRoutingKey("orden.creada.dlq")
                .build();
    }

    // Conexion de la cola principal con el exchange directo
    @Bean
    public Binding bindingOrdenCreada(
            @Qualifier("colaOrdenCreada") Queue cola,
            @Qualifier("exchangeDirecto") DirectExchange exchange) {

        return BindingBuilder
                .bind(cola)
                .to(exchange)
                .with(propiedades.getRoutingKeys().getOrdenCreada());
    }

    // Cola de mensajes fallidos
    @Bean
    public Queue colaOrdenCreadaDlq() {
        return QueueBuilder
                .durable(propiedades.getColas().getOrdenCreadaDlq())
                .build();
    }

    // Conexion de la DLQ con el exchange de errores
    @Bean
    public Binding bindingOrdenCreadaDlq(
            @Qualifier("colaOrdenCreadaDlq") Queue cola,
            @Qualifier("exchangeDeadLetter") DirectExchange exchange) {

        return BindingBuilder
                .bind(cola)
                .to(exchange)
                .with("orden.creada.dlq");
    }
}
