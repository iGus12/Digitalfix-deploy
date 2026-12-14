
# DigitalFix - Frontend React + Vite

Aplicación web para la gestión de órdenes de trabajo
de mantenimiento eléctrico, desarrollada para la
asignatura Desarrollo Cloud Native I de Duoc UC.

## Tecnologías utilizadas

- React
- Vite
- JavaScript
- Microsoft Entra ID
- MSAL
- JWT
- API REST
- Docker
- AWS

## Funcionalidades

- Inicio de sesión mediante Microsoft Entra ID.
- Control de acceso según roles de usuario.
- Dashboard.
- Gestión de órdenes de trabajo.
- Gestión de catálogo.
- Reportería e indicadores KPI.
- Consulta de eventos de auditoría.
- Historial de órdenes de trabajo.
- Notificaciones internas.

## Roles del sistema

- ADMIN
- SUPERVISOR
- CLIENTE
- AUDITOR

## Configuración del entorno

Crear un archivo `.env` tomando como referencia
el archivo `.env.example`.

Configurar las siguientes variables:

| Variable | Descripción |
|---|---|
| VITE_API_BASE_URL | Dirección de la API |
| VITE_AZURE_CLIENT_ID | Identificador de la aplicación |
| VITE_AZURE_TENANT_ID | Identificador del tenant |
| VITE_AZURE_REDIRECT_URI | URL de redirección |
| VITE_AZURE_API_SCOPE | Permiso de acceso a la API |

## Ejecución local

Instalar las dependencias:

```bash
npm install
```

Iniciar la aplicación:

```bash
npm run dev
```

Acceder desde:

http://localhost:5173

## Compilación

```bash
npm run build
```

Los archivos compilados se generan en la carpeta `dist`.

## Integración con el backend

El frontend se comunica con el BFF mediante
peticiones HTTP y utiliza tokens JWT obtenidos
desde Microsoft Entra ID.

Los servicios integrados son:

- Catalog
- Workorders
- Notificaciones
- Report
- Auditoría

El backend utiliza RabbitMQ y Kafka para la
comunicación asíncrona entre microservicios.

## Despliegue en AWS

La aplicación está preparada para recibir las
variables de entorno de producción durante
su compilación.

La arquitectura de despliegue contempla Docker,
AWS EC2, API Gateway, Caddy y HTTPS.

Las direcciones de conexión se configuran mediante
variables de entorno, evitando dependencias de
localhost dentro del código fuente.

## Seguridad

La autenticación se realiza mediante Microsoft
Entra ID y MSAL.

Las peticiones al backend incluyen el token JWT
mediante la cabecera Authorization Bearer.

El acceso a las funcionalidades está condicionado
por los roles asignados al usuario.

## Proyecto académico

Duoc UC - Desarrollo Cloud Native I.

Proyecto DigitalFix.
