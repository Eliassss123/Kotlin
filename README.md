# Induztek Protocolos de Prueba en Terreno

Aplicación móvil Android (Kotlin + Jetpack Compose) conectada a un backend de microservicios Spring Boot. Permite a técnicos e ingenieros de Induztek Ingeniería SpA registrar en terreno visitas, pruebas y protocolos de equipos eléctricos, entregar un acta inmediata al cliente y consultar el historial de cada equipo. Proyecto de la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles** (Evaluación Final Transversal), caso «Formalización inmediata de protocolos de prueba eléctrica en terreno». Solo usa datos ficticios.

| Dato | Detalle |
|---|---|
| Nombre de la app | Induztek Protocolos (`com.induztek.protocolos`) |
| Integrantes | [COMPLETAR: nombre y apellido integrante 1] · [COMPLETAR: nombre y apellido integrante 2] |
| Repositorio de la app | https://github.com/Eliassss123/Kotlin *(reemplazar por el repositorio entregado en AVA)* |
| Repositorio de microservicios | https://github.com/Benjamin-Negrete/Kotlin-Microservicios *(reemplazar por el repositorio entregado en AVA)* |
| APK firmado | [COMPLETAR: ruta, p. ej. `release/induztek-release.apk`] |
| Llave de firma (.jks) | [COMPLETAR: ruta, p. ej. `release/induztek-release.jks`] y su configuración en `app/build.gradle.kts` |

## Tecnologías

| Capa | Tecnología |
|---|---|
| UI | Jetpack Compose, Material Design 3, Navigation Compose |
| Arquitectura | MVVM (ViewModel + Repository + modelos de dominio), StateFlow |
| Persistencia local | **Room (SQLite)** con KSP |
| Sesión | SharedPreferences (`SessionManager`) |
| Red | Retrofit + OkHttp + Gson (consume los microservicios vía API Gateway) |
| Imágenes | Coil; fotos guardadas en el almacenamiento interno |
| Pruebas | JUnit4, MockK, MockWebServer, kotlinx-coroutines-test, JaCoCo |

## Arquitectura y estructura

```
app/src/main/java/com/induztek/protocolos/
├── data/
│   ├── local/        Room: AppDatabase, EquipoDao, PruebaDao, entidades y mappers
│   ├── remote/       Retrofit: AuthApi, CatalogApi, OperationsApi, RolesApi, MediaApi, DTOs, errores
│   └── repository/   Repositorios: combinan red + Room
├── domain/           Códigos de error y reglas de negocio
├── model/            Modelos de dominio (Equipo, Visita, Protocolo, Prueba, Acta, ...)
├── viewmodel/        Login, Equipo, Visita, Protocolo, Prueba, Admin
├── ui/               Pantallas Compose (login, equipos, visitas, protocolos, pruebas, actas, admin, perfil)
├── navigation/       NavHost de la app
└── util/             SessionManager, ImageStorageHelper, NotificationHelper
```

Responsabilidades: la **pantalla** solo muestra estado y emite eventos; el **ViewModel** valida y expone `StateFlow`; el **Repository** decide si los datos vienen del backend o de Room; el **modelo** no depende de Android.

## Persistencia local (Room) y trabajo sin conexión

La conectividad en terreno puede ser limitada, por eso la app guarda datos en el dispositivo con Room (`induztek.db`):

| Tabla | Para qué sirve |
|---|---|
| `equipos` | Copia del catálogo de equipos. Con conexión se renueva desde `catalog-service`; sin conexión se muestra esta copia. |
| `pruebas` | Copia de las pruebas ya enviadas (`ENVIADO`) **y cola de salida**: una prueba registrada sin conexión queda como `PENDIENTE` y se envía sola a `operations-service` cuando vuelve la red (al refrescar). Si el backend la rechaza queda en `ERROR`. |

**Local vs. externo.** La base MySQL de los microservicios es la fuente de verdad (compartida por todos los usuarios). Room es una copia por dispositivo que permite seguir trabajando sin red. La sesión (token) va aparte en SharedPreferences.

## Funcionalidades

- Inicio de sesión, registro, recuperación de contraseña por código de 6 dígitos (correo) y edición de perfil con foto.
- 4 roles con privilegios distintos: Técnico de terreno (P-01), Ingeniero de pruebas (P-02), Jefe técnico/Admin (P-03) y Cliente (P-04, solo lectura de su empresa).
- Gestión de equipos e instrumentos (con vigencia de calibración).
- Visitas técnicas, protocolos y pruebas con mediciones y fotos de evidencia (cámara o galería).
- Formalización de protocolos y emisión de acta de entrega al cliente.
- Historial de pruebas por equipo con alerta cuando la variación supera 25 %.
- Panel de administración de usuarios (aprobar, desactivar, cambiar rol, eliminar).
- Recursos nativos: **cámara**, **galería** y **notificaciones** (más vibración).
- Notificación de bienvenida (Android 13+ pide el permiso `POST_NOTIFICATIONS` al abrir la app).

## Endpoints usados (vía API Gateway)

Propios (microservicios; detalle y ejemplos en la Swagger UI del gateway, `/swagger-ui.html`):

| Servicio | Endpoints |
|---|---|
| identity | `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/password/{recovery,verify,reset}`, `GET /api/usuarios/me`, `PATCH /api/usuarios/me/perfil`, `GET /api/usuarios`, `PATCH /api/usuarios/{id}/estado`, `PATCH /api/usuarios/{id}/rol`, `DELETE /api/usuarios/{id}`, `POST /api/imagenes` |
| roles | `GET /api/roles`, `GET /api/roles/{code}`, `POST /api/roles` |
| catalog | `GET/POST /api/equipos`, `GET/PUT /api/equipos/{codigo}`, `GET /api/equipos/duplicados`, `GET/POST /api/instrumentos`, `PUT /api/instrumentos/{id}/calibracion`, `PUT /api/instrumentos/{id}/estado` |
| operations | `GET/POST /api/visitas`, `PATCH /api/visitas/{id}/cerrar`, `GET/POST /api/protocolos`, `POST /api/protocolos/{id}/formalizar`, `GET/POST /api/pruebas`, `GET /api/equipos/{codigo}/pruebas`, `GET/POST /api/actas` |

Externos: [COMPLETAR: API pública usada, p. ej. REST Countries / OpenWeather, y su endpoint].

Los códigos de error HTTP y de la app están en `docs/CodigosHTTP.md` y `docs/CodigosError.md`.

## Cómo ejecutar el proyecto

Requisitos: Android Studio reciente, JDK 21 (el wrapper usa Gradle 8.13) y Android SDK 35.

1. **Backend**: en el repositorio de microservicios, copiar `.env.example` a `.env`, completar los valores y ejecutar `docker compose up --build`. El gateway queda en el puerto 8080 y Eureka en 8761.
2. **URL del backend** (la app la lee en este orden: `-PINDUZTEK_API_BASE_URL`, variable de entorno, `local.properties`):
   - Emulador: `INDUZTEK_API_BASE_URL=http://10.0.2.2:8080/`
   - Teléfono físico con túnel: la URL HTTPS pública del túnel, con `/` final.
   - Se define en `local.properties` (no se versiona), por ejemplo: `INDUZTEK_API_BASE_URL=https\://mi-tunel.devtunnels.ms/`
3. Abrir la carpeta en Android Studio, esperar la sincronización de Gradle y ejecutar ▶ en el emulador o dispositivo.
4. APK de depuración por consola: `.\gradlew.bat :app:assembleDebug`.

## Pruebas unitarias y cobertura

```
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:createDebugUnitTestCoverageReport
```

El reporte de cobertura queda en `app/build/reports/coverage/test/debug/index.html`. Las pruebas cubren ViewModels, reglas de negocio, mappers, manejo de errores HTTP, repositorios y la capa Room (`LocalMappersTest`, `EquipoRepositoryLocalTest`, `PruebaRepositoryLocalTest`). Cada clase de prueba lista sus criterios de aceptación (`CA-XXX-NN`).

## Evidencia de trabajo colaborativo

- Commits por persona: `git shortlog -sne --all`
- Planificación: [COMPLETAR: enlace al tablero Trello]
