
# DigitalFix - Microservicio Report

## Descripción

Microservicio de reportes para la plataforma DigitalFix, desarrollado
con Java 17 y Spring Boot 4.1.3.

Su función es generar indicadores sobre las órdenes de trabajo,
permitiendo consultar información operacional y conocer cuáles son
los servicios más solicitados.

Este microservicio forma parte de la arquitectura de DigitalFix
y está diseñado para recibir eventos de Workorders mediante Kafka.

## Tecnologías utilizadas

- Java 17
- Spring Boot 4.1.3
- Maven
- Spring Web MVC
- Spring Data JPA
- Spring Security
- OAuth2 Resource Server
- Apache Kafka
- Oracle Database
- H2 para desarrollo local
- JUnit 5
- Mockito

## Funcionalidades

### Indicadores de órdenes

Permite consultar:

- Total de órdenes creadas durante un período.
- Órdenes por estado.
- Órdenes cerradas y canceladas.
- Tiempo promedio de resolución cuando existen datos válidos.

### Servicios más solicitados

Entrega un listado de hasta cinco servicios, ordenados
según la cantidad de órdenes recibidas durante el período.

## Endpoints

### Consultar indicadores

GET /api/report/kpis?range=last24h

Rangos admitidos:

- last24h
- last7d
- last30d

### Consultar servicios más solicitados

GET /api/report/top-services?range=last7d

Rangos admitidos:

- last24h
- last7d
- last30d

## Seguridad

El microservicio utiliza Spring Security y OAuth2 Resource Server.

La configuración principal está preparada para validar tokens JWT
emitidos por Microsoft Entra ID.

Los roles previstos para consultar los reportes son:

- ADMIN
- SUPERVISOR
- OPERADOR
- AUDITOR

Los nombres definitivos deben coincidir con los roles configurados
en Microsoft Entra ID y con la autorización del BFF.

El perfil local permite realizar pruebas de desarrollo sin JWT.
No debe utilizarse en producción.

## Integración Kafka

Report incluye un consumidor de eventos de órdenes de trabajo.

El consumidor está preparado para:

- Recibir mensajes JSON.
- Convertirlos al DTO WorkOrderEvent.
- Validar campos obligatorios.
- Actualizar información de las órdenes.
- Registrar identificadores de eventos procesados.
- Ignorar eventos repetidos.
- Evitar que eventos antiguos sobrescriban información reciente.

También incorpora una configuración de reintentos y un tópico DLT
para tratar los mensajes que no se puedan procesar.

La integración con un broker Kafka real está pendiente de validación.

## Configuración

Variables de entorno previstas:

- DB_URL
- DB_USER
- DB_PASSWORD
- AZURE_ISSUER_URI
- AZURE_API_AUDIENCE
- KAFKA_BOOTSTRAP_SERVERS

Puerto de desarrollo:

8085

El archivo application-local.properties utiliza una base de datos
H2 temporal para desarrollo.

## Pruebas

Se implementaron pruebas para:

- Cálculo de KPIs.
- Servicios más solicitados.
- Validación de rangos.
- Conversión de roles JWT.
- Autorización HTTP.
- Procesamiento básico de eventos Kafka.
- Detección de eventos repetidos y antiguos.
- Rechazo de eventos incompletos.

Para ejecutar los cuatro grupos de pruebas:

./mvnw.cmd clean test "-Dtest=ReportServiceTest,SecurityConfigTest,ReportSecurityHttpTest,ReportKafkaConsumerTest"

## Estado del proyecto

La estructura y la lógica principal del microservicio están
implementadas y cuentan con pruebas automatizadas.

Pendiente de integración y validación:

- Contrato definitivo de eventos con Workorders.
- Broker Kafka y tópico DLT.
- Persistencia real en Oracle.
- Integración con BFF.
- Validación JWT con Microsoft Entra ID.
- Pruebas de endpoints en Postman.
- Despliegue con Docker y AWS.

## Proyecto académico

DigitalFix - Desarrollo Cloud Native 1.
