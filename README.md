# ReporteZona — Plataforma Móvil de Reporte e Incidencias Urbanas

Aplicación móvil nativa para Android (**Jetpack Compose + Clean Architecture + MVVM + Hilt**) respaldada por una API REST propia desplegada en **AWS EC2** con **FastAPI, MySQL 8, HTTPS (Caddy + nip.io)** y **Firebase Cloud Messaging (FCM)**.

## URL de Producción y Documentación API
* **Base URL (HTTPS):** `https://54.234.88.129.nip.io/`
* **Documentación Interactiva (Swagger UI):** `https://54.234.88.129.nip.io/docs`
* **Especificación OpenAPI:** `https://54.234.88.129.nip.io/openapi.json`

---

## Arquitectura del Proyecto

```text
ReporteZona/
├── app/                          # Cliente Android (Kotlin, Jetpack Compose, Hilt)
│   └── src/main/java/com/example/reportezona/
│       ├── data/                 # Retrofit, DTOs (@Serializable), Mappers, Room, DataStore, Hardware DataSources
│       ├── domain/               # Modelos puros, interfaces de repositorio y Casos de Uso
│       ├── presentation/         # Navegación por rol, ViewModels (StateFlow) y pantallas Compose
│       └── di/                   # Módulos de inyección de dependencias (Hilt)
└── backend/                      # API REST en Python (FastAPI + SQLAlchemy + PyMySQL)
    ├── main.py                   # Endpoints REST y validación de roles (RBAC)
    ├── auth.py                   # Generación/verificación JWT y hashing bcrypt
    ├── models.py                 # Modelos ORM MySQL
    ├── schemas.py                # Validación de entrada/salida (Pydantic)
    ├── services.py               # Almacenamiento de evidencia y notificaciones push FCM
    ├── database.py               # Sesión de base de datos
    ├── schema.sql                # Script DDL de tablas MySQL
    └── requirements.txt          # Dependencias Python

Tecnologías ClaveAndroid: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt, Retrofit 3, kotlinx.serialization, OkHttp (AuthInterceptor + Authenticator), Room, DataStore, WorkManager, Firebase Cloud Messaging.Hardware integrado: Cámara (captura de evidencia), GPS / FusedLocationProvider (geolocalización del reporte) y Acelerómetro (detección de vibración/baches en ruta).Backend: Python, FastAPI, Uvicorn, SQLAlchemy, MySQL 8, JWT (python-jose), Firebase Admin SDK, Caddy Reverse Proxy (TLS/HTTPS automático).Endpoints Principales de la APIMétodoRutaRol requeridoDescripciónPOST/auth/registerPúblicoRegistro de usuario (CIUDADANO u OPERADOR) y emisión de JWT.POST/auth/loginPúblicoInicio de sesión y emisión de JWT.GET/users/meAutenticadoPerfil del usuario autenticado.GET/incidentsAutenticadoLista de incidencias reportadas.POST/incidentsAutenticadoCreación de nueva incidencia urbana.POST/incidents/uploadAutenticadoSubida de fotografía de evidencia (retorna URL pública).PATCH/incidents/{id}/statusOPERADORActualización de estado (PENDIENTE, EN_PROCESO, RESUELTO) y disparo de notificación push FCM al ciudadano.DELETE/incidents/{id}OPERADOREliminación de incidencia.POST/contactAutenticadoEnvío de mensaje de soporte/contacto ciudadano.POST/devicesAutenticadoRegistro de token FCM del dispositivo tras iniciar sesión.DELETE/devices/{fcmToken}AutenticadoDesvinculación del token FCM al cerrar sesión.Pasos de Ejecución1. Ejecutar la App AndroidClonar el repositorio:Bashgit clone [https://github.com/HENRINT/ReporteZona.git](https://github.com/HENRINT/ReporteZona.git)
Abrir la carpeta raíz en Android Studio (Ladybug o superior).Colocar el archivo google-services.json de Firebase dentro de app/.Sincronizar Gradle (Sync Project with Gradle Files) y ejecutar en un dispositivo físico o emulador con Android 8.0 (API 26) o superior (recomendado Android 13+ para probar el permiso POST_NOTIFICATIONS).2. Ejecutar el Backend (Referencia de Despliegue)Bashcd backend
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
cp .env.example .env   # Configurar DATABASE_URL, JWT_SECRET_KEY y FIREBASE_CREDENTIALS_PATH
mysql -u root -p < schema.sql
uvicorn main:app --host 0.0.0.0 --port 8000