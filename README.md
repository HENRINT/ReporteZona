# ReporteZona — Plataforma Móvil de Reporte e Incidencias Urbanas

Aplicación móvil nativa para Android (**Jetpack Compose + MVVM + Hilt + Retrofit + Room**) respaldada por una API REST propia desplegada en **AWS EC2** con **FastAPI, MySQL 8, HTTPS (Caddy + nip.io)** y **Firebase Cloud Messaging (FCM)**.

## URL de Producción y Documentación API
* **Base URL (HTTPS):** `https://44.195.199.114.nip.io/`
* **Documentación Interactiva (Swagger UI):** `https://44.195.199.114.nip.io/docs`
* **Especificación OpenAPI:** `https://44.195.199.114.nip.io/openapi.json`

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
```

## Tecnologías Clave

* **Android:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, Hilt, Retrofit, kotlinx.serialization, OkHttp (`AuthInterceptor`), Room, DataStore, WorkManager, Firebase Cloud Messaging. (`minSdk = 24`, `targetSdk = 35`).
* **Hardware Integrado:** Cámara (captura de evidencia), GPS / FusedLocationProvider (geolocalización del reporte) y Acelerómetro (detección de vibración/baches en ruta).
* **Backend:** Python, FastAPI, Uvicorn, SQLAlchemy, MySQL 8, JWT (`python-jose`), Firebase Admin SDK, Caddy Reverse Proxy (TLS/HTTPS automático).

---

## Endpoints Principales de la API

| Método | Ruta | Rol Requerido | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/register` | Público | Registro de usuario (CIUDADANO u OPERADOR) y emisión de JWT. |
| `POST` | `/auth/login` | Público | Inicio de sesión y emisión de JWT. |
| `GET` | `/users/me` | Autenticado | Perfil del usuario autenticado. |
| `GET` | `/incidents` | Autenticado | Lista de incidencias reportadas. |
| `POST` | `/incidents` | Autenticado | Creación de nueva incidencia urbana. |
| `POST` | `/incidents/upload` | Autenticado | Subida de fotografía de evidencia (retorna URL pública). |
| `PATCH` | `/incidents/{id}/status` | OPERADOR | Actualización de estado (PENDIENTE, EN_PROCESO, RESUELTO) y disparo de push FCM. |
| `DELETE` | `/incidents/{id}` | OPERADOR | Eliminación de incidencia. |
| `POST` | `/contact` | Público / Autenticado | Envío de mensaje de soporte/contacto ciudadano. |
| `POST` | `/devices` | Autenticado | Registro de token FCM del dispositivo. |
| `DELETE` | `/devices/{fcm_token}` | Autenticado | Desvinculación de token FCM. |

---

## Pasos de Ejecución

### 1. Ejecutar la App Android
1. Clonar el repositorio:
   ```bash
   git clone https://github.com/HENRINT/ReporteZona.git
   ```
2. Abrir la carpeta raíz en Android Studio.
3. Colocar el archivo `google-services.json` de Firebase dentro de `app/`.
4. Sincronizar Gradle (`Sync Project with Gradle Files`) y ejecutar en un dispositivo o emulador con Android 7.0+ (`minSdk = 24`).

### 2. Ejecutar el Backend
```bash
cd backend
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
cp .env.example .env   # Configurar DATABASE_URL, JWT_SECRET_KEY y FIREBASE_CREDENTIALS_PATH
mysql -u root -p < schema.sql
uvicorn main:app --host 0.0.0.0 --port 8000
```
