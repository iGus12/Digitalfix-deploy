
package cl.digitalfix.notificacion.evento;

import cl.digitalfix.notificacion.gmail.GmailMensaje;
import cl.digitalfix.notificacion.gmail.NotificacionServiceGmail;
import cl.digitalfix.notificacion.interna.NotificacionInterna;
import cl.digitalfix.notificacion.interna.NotificacionInternaService;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class OrdenCreadaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(OrdenCreadaConsumer.class);

    private final ObjectMapper objectMapper;
    private final NotificacionServiceGmail servicioGmail;
    private final NotificacionInternaService servicioInterno;

    public OrdenCreadaConsumer(
            ObjectMapper objectMapper,
            NotificacionServiceGmail servicioGmail,
            NotificacionInternaService servicioInterno) {

        this.objectMapper = objectMapper;
        this.servicioGmail = servicioGmail;
        this.servicioInterno = servicioInterno;
    }

    @RabbitListener(
            queues = "${digitalfix.mensajes.colas.orden-creada}"
    )
    public void recibirEvento(
            Message mensaje,
            Channel canal) throws IOException {

        long tag = mensaje.getMessageProperties().getDeliveryTag();

        try {
            String contenido = new String(
                    mensaje.getBody(),
                    StandardCharsets.UTF_8
            );

            OrdenCreadaEvent evento = objectMapper.readValue(
                    contenido,
                    OrdenCreadaEvent.class
            );

            if (evento.ordenId() == null
                    || evento.usuarioId() == null
                    || evento.usuarioId().isBlank()) {

                throw new IllegalArgumentException(
                        "El evento OrdenCreada contiene datos invalidos"
                );
            }

            // Notificaciones decide si corresponde enviar un correo
            String correo = evento.correoUsuario();

            if (correo != null
                    && correo.matches(
                            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
                    )) {

                GmailMensaje datosCorreo = new GmailMensaje(
                        correo,
                        "Nueva orden de trabajo - DigitalFix",
                        "Se ha creado correctamente la orden de trabajo N.º "
                                + evento.ordenId()
                                + " en DigitalFix.",
                        String.valueOf(evento.ordenId())
                );

                servicioGmail.enviarCorreo(datosCorreo);

            } else {
                log.info(
                        "Orden {} sin correo valido. Se omite Gmail.",
                        evento.ordenId()
                );
            }

            // Notificaciones construye el aviso para la campanita
            NotificacionInterna aviso = new NotificacionInterna();

            aviso.setUsuarioId(evento.usuarioId());
            aviso.setTitulo("Nueva orden de trabajo");
            aviso.setMensaje(
                    "Se ha creado correctamente la orden de trabajo N.º "
                            + evento.ordenId()
            );
            aviso.setOrdenId(evento.ordenId());

            servicioInterno.crear(aviso);

            // Confirmar solamente cuando termina el procesamiento
            canal.basicAck(tag, false);

            log.info(
                    "Evento OrdenCreada procesado correctamente. Orden ID: {}",
                    evento.ordenId()
            );

        } catch (Exception error) {

            log.error(
                    "Error al procesar el evento OrdenCreada",
                    error
            );

            canal.basicNack(tag, false, false);
        }
    }
}
