CREADO POR KEVIN ARAYA

# ms-digitalfix-auditoria

Microservicio de auditoria de DigitalFix. Consume eventos de Kafka, los guarda en Oracle y los expone con una API de solo lectura.

## Topicos

| Topico | Particiones | Replicas | Politica | Retencion |
|---|---|---|---|---|
| workorders.events | 3 | 3 | delete | 7 dias |
| audit.timeline | 3 | 3 | compact,delete | 30 dias |
| workorders.events.DLT | 3 | 3 | delete | 14 dias |

El servicio escucha `workorders.events` y `audit.timeline` con el grupo `audit-group`.
Todo se configura en `application.yml` (bloque `digitalfix.kafka`).

## Estructura

- `config`: `KafkaTopicosConfig` (crea los topicos) y `KafkaErrorConfig` (reintentos y DLT). Leen los valores del yml con `@Value`
- `consumidor`: `ConsumidorAuditoria` (@KafkaListener)
- `servicio`: `AuditoriaService` (valida, evita duplicados y guarda)
- `repositorio`, `modelo`: acceso a Oracle (tabla AUDITORIA_EVENTO)
- `controlador`: `AuditoriaController` (solo GET)
- `dto`: `AuditoriaMensaje` (evento de Kafka) y `AuditoriaEventoDto` (respuesta de la API)
- `excepcion`: error recuperable y no recuperable

## Evento

```json
{
  "eventoId": "evt-001",
  "tipoEvento": "ORDER_CREATED",
  "ordenId": "WO-1",
  "usuario": "cliente1",
  "rol": "CLIENTE",
  "fecha": "2026-01-01T10:00:00Z",
  "origen": "workorders-svc",
  "detalle": "orden creada"
}
```

Tipos de evento: ORDER_CREATED, ORDER_ASSIGNED, ORDER_STARTED, ORDER_CLOSED.
La clave del mensaje es el `ordenId`, asi todos los eventos de una orden van a la misma particion y se mantiene el orden.

## Errores

| Situacion | Que pasa |
|---|---|
| Todo bien | se guarda y se hace commit del offset |
| Evento repetido (mismo eventoId) | se ignora |
| JSON malo o faltan datos | va directo a `workorders.events.DLT` |
| Falla la base de datos | 3 reintentos (1 seg entre cada uno) y despues va al DLT |

## API (solo lectura)

- `GET /api/audit/eventos?usuario=&tipoEvento=&desde=&hasta=&pagina=&tamano=`
- `GET /api/audit/ordenes/{ordenId}/timeline`

## Probar en el PC

```
docker compose up -d
```

Con un solo broker hay que bajar las replicas:

```
set KAFKA_REPLICAS=1        (Windows)
export KAFKA_REPLICAS=1     (Linux / Mac)
mvn spring-boot:run
```

1. Kafka UI: http://localhost:8080 (en Topics aparecen los 3 topicos)
2. Topics > workorders.events > Produce Message: clave `WO-1` y el JSON de arriba
3. Ver el resultado: http://localhost:8085/api/audit/ordenes/WO-1/timeline
4. Para el DLT, mandar un mensaje sin `tipoEvento`: aparece en `workorders.events.DLT`

Para ver el lag en Kafka UI: parar el servicio, mandar 5 mensajes, mirar Consumers > audit-group (lag = 5), levantar el servicio y el lag baja a 0.

Para Oracle en la nube se cambian las variables `ORACLE_URL`, `ORACLE_USER` y `ORACLE_PASSWORD`.
