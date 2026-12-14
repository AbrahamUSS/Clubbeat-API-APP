# ClubBeat v2 — Spring Boot + Flutter

Proyecto **nuevo y separado** para reimplementar ClubBeat con Spring Boot y Flutter, conservando intacta
la versión anterior que vive en la raíz del repositorio (`src/`, `android/`, `sql/`, `scripts/` y `docs/`).

El plan completo está en [`docs/PLAN_MIGRACION.md`](docs/PLAN_MIGRACION.md).

## Estado

- [x] Plan de migración detallado.
- [x] Fase 0 — entorno y esqueleto.
- [x] Fase 1 — base de datos y entidades.
- [x] Fase 2 — seguridad y autenticación.
- [x] Fase 3 — catálogo y administración.
- [x] Fase 4 — sesiones y participación.
- [x] Fase 5 — propuestas, votos y cola.
- [x] Fase 6 — desempate y tiempo real.
- [x] Fase 7 — app Flutter (APK compilado e instalado en emulador Android; flujo E2E verificado).
- [ ] Fase 8 — pruebas, despliegue y documentación (Dockerfile, `render.yaml` y perfil `prod` listos; falta desplegar en tu cuenta de Render).

## Estructura

```
clubbeat-v2/
  backend/          # API Spring Boot (Maven)
  app/              # App Flutter
  docs/             # Plan, manual y decisiones
```

Las migraciones Flyway viven en `backend/src/main/resources/db/migration`:

- `V1__esquema_base.sql`: 17 tablas, constraints, índices parciales y la vista
  `vw_clasificacion_propuestas`.
- `V2__datos_iniciales.sql`: configuración 3 propuestas / 60 s / desempate 90 s y el escenario demo
  (`ClubBeat Demo`, `Sala Principal`, administrador `demo@clubbeat.local`).

## Entorno local verificado

| Componente | Versión / ruta |
|---|---|
| Java | 27.0.1 |
| Maven | 3.10.x (wrapper incluido: `mvnw.cmd`) |
| Spring Boot | 4.2.0 |
| PostgreSQL | 18.7 portable en `C:\Users\Abraham Sandoval\AppData\Local\clubbeat`, puerto **5433** |
| Bases locales | `clubbeat_v2` y `clubbeat_v2_test`, usuario `postgres`, contraseña `clubbeat` |
| Flutter | 3.50.2 stable en `C:\Users\Abraham Sandoval\flutter` |
| Dart | 3.14.2 |
| Android SDK | `C:\Android\sdk` (junction a `%LOCALAPPDATA%\Android\Sdk`) |
| Android NDK | 28.2.13676358 (r28c, requerido por Flutter 3.50) |
| Git | 2.56.1 |

## Arranque del backend

```powershell
# 1. Iniciar PostgreSQL local (si no está corriendo)
& 'C:\Users\Abraham Sandoval\AppData\Local\clubbeat\pgsql\bin\pg_ctl.exe' `
  -D 'C:\Users\Abraham Sandoval\AppData\Local\clubbeat\data' `
  -l 'C:\Users\Abraham Sandoval\AppData\Local\clubbeat\postgres.log' start

# 2. Arrancar la API
cd clubbeat-v2\backend
.\mvnw.cmd spring-boot:run

# 3. Verificar
curl http://localhost:8080/api/salud
```

Respuesta esperada:

```json
{
  "estado": "ok",
  "aplicacion": "clubbeat-api",
  "version": "0.7.0-fase6",
  "marco": "Spring Boot",
  "fecha": "2026-12-10T15:35:40Z",
  "baseDeDatos": "ok"
}
```

- Swagger UI: <http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- Actuator health: <http://localhost:8080/actuator/health>

Las variables de conexión se pueden sobreescribir con `CLUBBEAT_DB_URL`, `CLUBBEAT_DB_USER` y
`CLUBBEAT_DB_PASSWORD` (ver `backend/.env.example`).

## Autenticación

La Fase 2 implementa registro, login y perfil con JWT HS256.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `POST` | `/api/auth/registro` | público | `201` + sesión y `Location: /api/auth/yo` |
| `POST` | `/api/auth/login` | público | `200` + sesión |
| `GET` | `/api/auth/yo` | `Bearer` | `200` + perfil y membresías |

Una sesión tiene la forma `{"token", "expira", "usuario"}`; `usuario` incluye
`idUsuario`, `nombre`, `correo`, `esAdministradorGeneral` y `membresias`. El correo se normaliza
(recorte y minúsculas) y la contraseña exige 8–128 caracteres con al menos una letra y un número.
Los errores de autenticación usan `ProblemDetails` con `status`, `title`, `detail`, `instance`,
`type` y `codigo`.

```powershell
# Registro (devuelve token)
curl.exe -s -X POST http://localhost:8080/api/auth/registro `
  -H "Content-Type: application/json" `
  --data-binary '{\"nombre\":\"Ana\",\"correo\":\"ana@clubbeat.local\",\"contrasena\":\"ClaveSegura2026\"}'

# Perfil con token
curl.exe -s http://localhost:8080/api/auth/yo -H "Authorization: Bearer <TOKEN>"
```

- El JWT se firma con `clubbeat.jwt.secreto`, configurable con `CLUBBEAT_JWT_SECRET`
  (mínimo 32 caracteres; el valor por defecto es solo para desarrollo local).
- Vigencia por defecto: 480 minutos.
- `POST /api/auth/registro` y `POST /api/auth/login` tienen límite por IP
  (`clubbeat.auth.limite-por-minuto`, 20 por defecto) y responden `429` con `Retry-After`.
- Sin token o con token inválido/expirado, `GET /api/auth/yo` responde `401` `ProblemDetails`.

## Catálogo y administración

La Fase 3 agrega discotecas, salas, membresías y la asignación de DJ por sala. Todas las rutas
exigen `Bearer`; el rol se revalida contra la base en cada operación (el token solo identifica al
usuario).

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `GET` | `/api/discotecas` | Token | Discotecas visibles y `miRol` (prioriza `ADMIN_DISCOTECA`) |
| `GET` | `/api/discotecas/{id}/salas` | Token | Salas con `sesionesEnCurso` |
| `POST` | `/api/discotecas/{id}/salas` | Admin | `201` + sala y `Location` |
| `GET` | `/api/discotecas/{id}/sesiones` | Token | Sesiones de la discoteca |
| `POST` | `/api/discotecas/{id}/miembros` | Admin | `200` + `idMembresia` |
| `GET` | `/api/discotecas/{id}/dj-salas` | Admin | Salas y DJ responsable |
| `POST` | `/api/discotecas/{id}/salas/{idSala}/dj` | Admin | Asigna o reasigna al DJ |
| `DELETE` | `/api/discotecas/{id}/salas/{idSala}/dj` | Admin | Libera la sala conservando historial |
| `GET` | `/api/dj/salas` | Token | Solo las salas asignadas al DJ autenticado |

Reglas:

- El nombre de sala se recorta, exige 1–100 caracteres y es único por discoteca sin distinguir
  mayúsculas (`409` `sql_52033`). La descripción admite hasta 500 caracteres (`sql_52034`).
- Una membresía `DJ` exige al menos una sala activa de la discoteca (`sql_52031`); una sala de otra
  discoteca o inactiva responde `sql_52032`.
- Cada sala tiene un único DJ activo. Las reasignaciones desactivan la fila anterior y conservan el
  historial en `dj_sala`; un usuario puede ser `ADMIN_DISCOTECA` y `DJ` a la vez.
- El administrador general ve todas las discotecas activas; el resto solo aquellas con membresía.

## Sesiones, código de acceso y participación

La Fase 4 implementa el ciclo de vida de la sesión y el ingreso de asistentes con un código corto.
Solo el DJ responsable de la sesión opera las transiciones; la administración de la discoteca puede
liberar una sesión abandonada.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `POST` | `/api/sesiones` | DJ de la sala | `201` + `idSesion` y `Location` |
| `GET` | `/api/sesiones/{id}` | DJ, admin o participante | Detalle, contadores y `miParticipacion` |
| `POST` | `/api/sesiones/{id}/abrir` | DJ responsable | `200` + código y expiración |
| `POST` | `/api/sesiones/{id}/codigo` | DJ responsable | `200` + código regenerado |
| `POST` | `/api/sesiones/{id}/pausar` | DJ responsable | `204` |
| `POST` | `/api/sesiones/{id}/reanudar` | DJ responsable | `204` (exige código vigente) |
| `POST` | `/api/sesiones/{id}/cerrar` | DJ responsable | `204` + cierre atómico |
| `POST` | `/api/sesiones/{id}/cancelar` | DJ responsable | `204` (solo programada) |
| `POST` | `/api/sesiones/{id}/liberar` | Admin de la discoteca | `204` |
| `POST` | `/api/sesiones/ingresar` | Token | `200` + `esReingreso` (idempotente) |
| `DELETE` | `/api/sesiones/{id}/participacion` | Token | `204` |
| `GET` | `/api/sesiones/{id}/participantes` | DJ, admin o participante activo | Lista de participantes |
| `POST` | `/api/sesiones/{id}/participantes/{p}/bloquear` | DJ responsable | `204` |

Reglas:

- El código tiene 6 caracteres del alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`, se guarda solo como
  hash HMAC-SHA256 y nunca se vuelve a exponer. Acepta minúsculas, espacios y guiones.
- Vigencia por defecto de 240 minutos (`CLUBBEAT_ACCESO_MINUTOS`); el secreto se configura con
  `CLUBBEAT_ACCESO_CLAVE` (mínimo 32 caracteres) y la longitud con `CLUBBEAT_ACCESO_LONGITUD`.
- Una sala solo admite una sesión `ACTIVA` o `PAUSADA`; el índice único protege la carrera (`409`
  `sql_52026`).
- El ingreso es idempotente: repetirlo devuelve la misma participación. Desde `RETIRADA` se reactiva
  con `esReingreso=true`; desde `BLOQUEADA` se rechaza (`403` `sql_52025`).
- El cierre y la liberación resuelven en una transacción el historial en curso, la cola, las
  propuestas abiertas, la ronda de desempate y las participaciones activas, y anulan el código.
- `POST /api/sesiones/ingresar` limita a 10 intentos por minuto y por IP (`clubbeat.auth.ingreso-por-minuto`),
  con `429`, `codigo: demasiadas_solicitudes` y `Retry-After`.

## Canciones, propuestas, votos y decisiones

La Fase 5 completa el flujo musical: catálogo, propuestas de los asistentes, votos, ranking y las
ocho acciones del DJ responsable. Todas las reglas viven en el servidor.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `GET` | `/api/canciones?texto=&limite=` | Token | Hasta 100 canciones activas |
| `POST` | `/api/canciones` | Token | `201` nueva / `200` existente + `esNueva` |
| `POST` | `/api/sesiones/{id}/propuestas` | Participante activo | `201` + `idPropuesta` y `Location` |
| `GET` | `/api/sesiones/{id}/propuestas` | DJ, admin o participante | Ranking, `misVotos` y marcas de empate |
| `POST` | `/api/sesiones/{id}/propuestas/{p}/votos` | Participante activo | `204` (un voto por propuesta) |
| `POST` | `/api/sesiones/{id}/propuestas/{p}/decision` | DJ responsable | Acción aplicada y estado nuevo |
| `GET` | `/api/sesiones/{id}/decisiones` | DJ responsable o admin | Auditoría con DJ, canción y motivo |

Reglas:

- El título y el artista son obligatorios; el duplicado se compara sin distinguir mayúsculas por
  título, artista y versión (`Original` si falta). La duración debe ser mayor que cero (`sql_52120`).
- Cada participante activo puede proponer como máximo 3 canciones y debe esperar 60 s entre una y
  otra (límites de `configuracion_propuesta`; el intervalo responde `429` `sql_52103` y el máximo
  `409` `sql_52102`). Una canción solo se propone una vez por sesión (`sql_52101`).
- Solo el DJ responsable decide. Las transiciones permitidas son: `APROBAR` desde `PENDIENTE` o
  `POSPUESTA`; `POSPONER` desde `PENDIENTE` o `APROBADA`; `RECHAZAR` desde `PENDIENTE`, `APROBADA` o
  `POSPUESTA`; `ENCOLAR` desde `APROBADA`; `INICIAR` desde `EN_COLA`; `FINALIZAR` desde
  `REPRODUCIENDOSE`; `OMITIR` desde `EN_COLA` o `REPRODUCIENDOSE`; `RETIRAR` desde `PENDIENTE`,
  `APROBADA`, `POSPUESTA` o `EN_COLA` (`409` `sql_51009`).
- `POSPONER`, `RECHAZAR` y `OMITIR` exigen motivo (`400` `motivo_requerido`). Una acción desconocida
  responde `400` `accion_invalida` y un no-DJ `403` `sql_51008`.
- `APROBAR` abre la votación; cualquier otra acción la cierra. Solo hay una canción
  `REPRODUCIENDOSE` por sesión (`409` `sql_51011`); la cola se ordena con `MAX(orden)+1` y el historial
  de reproducción registra el inicio, el fin y el resultado.
- Cada decisión se audita en `historial_decisiones_dj` con estado anterior, nuevo, motivo, DJ y fecha.
- Las notificaciones `SesionNotifier` se emiten después del commit y se publican por WebSocket/STOMP
  (ver la sección siguiente).

## Desempate y tiempo real

La Fase 6 añade la ronda de desempate, su cierre automático y el canal en vivo del panel.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `POST` | `/api/sesiones/{id}/desempate` | DJ responsable | `200` + `idRonda`, `fechaCierrePrevista` y candidatas |
| `GET` | `/api/sesiones/{id}/desempate` | DJ, admin o participante activo | Última ronda, segundos restantes, votos y `miVoto` |
| `POST` | `/api/sesiones/{id}/desempate/{ronda}/votos` | Participante activo | `204` (un voto por ronda) |
| `POST` | `/api/sesiones/{id}/desempate/{ronda}/cerrar` | DJ responsable | Resultado con la ganadora marcada |

Reglas:

- Sin cuerpo, el DJ abre la ronda con el empate más alto entre las propuestas `APROBADA` y
  `EstadoVotacion=ABIERTA`. También puede enviar `{"idPropuestas":[...]}` para elegir las candidatas.
- Se exigen al menos dos candidatas (`409` `sql_52111`) y todas deben estar aprobadas, abiertas y en la
  misma sesión (`400` `sql_52110`). Una sesión solo admite una ronda abierta (`409` `sql_52107`).
- Al abrir, las candidatas se congelan (`EstadoVotacion=CERRADA`): la votación normal responde
  `409` `sql_51006`. Cada participante activo vota una sola candidata (`409` `sql_52109`); un intruso
  recibe `403` `sql_52106` y una ronda cerrada `409` `sql_52108`.
- La ronda dura 90 s por defecto (`duracion_desempate_segundos`, configurable entre 10 y 600). Un
  planificador la cierra cuando vence, y cerrar la sesión cierra cualquier ronda abierta.
- La ganadora se decide por votos de desempate; si persiste el empate gana la propuesta más antigua
  (`fechaPropuesta`, luego `idPropuesta`). No se encola automáticamente: el DJ usa `ENCOLAR`.
- El canal en vivo usa WebSocket/STOMP en `/ws`. El JWT viaja en la cabecera `Authorization` del frame
  `CONNECT`; solo se permite suscribirse a `/topic/sesion/{id}` con acceso real a la sesión. Los eventos
  (`sesionActualizada`, `participacionCambiada`, `propuestaActualizada`, `desempateActualizado`) se
  publican después del commit.

```javascript
// Cliente STOMP
const cliente = new StompJs.Client({ brokerURL: "ws://localhost:8080/ws" });
cliente.connectHeaders = { Authorization: `Bearer ${token}` };
cliente.onConnect = () => cliente.subscribe(`/topic/sesion/${idSesion}`, (mensaje) => {
  console.log(JSON.parse(mensaje.body)); // { tipo, idSesion, fecha, datos }
});
cliente.activate();
```

## Pruebas y empaquetado

```powershell
cd clubbeat-v2\backend
.\mvnw.cmd test          # 54 pruebas: contexto, esquema, salud, autenticación, catálogo, sesiones, canciones, propuestas, decisiones, desempate y tiempo real
.\mvnw.cmd package       # genera target\clubbeat-api-0.0.1-SNAPSHOT.jar
```

Con la API en marcha, la verificación real de propuestas y decisiones se ejecuta con:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File clubbeat-v2\scripts\prueba-fase5.ps1
```

Y la de desempate y cierre automático con:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File clubbeat-v2\scripts\prueba-fase6.ps1
```

Los scripts ajustan temporalmente la configuración con `psql` (`segundos_entre_propuestas` y
`duracion_desempate_segundos`) y la restauran al terminar.

## App Flutter (Fase 7)

La app está en `clubbeat-v2/app` y cubre login, registro, home por rol, ingreso de asistentes por
código, propuestas, votos, moderación del DJ, cola, desempate y administración de salas/membresías.

```powershell
cd clubbeat-v2\app
flutter pub get
flutter run -d chrome --dart-define=API_BASE_URL=http://localhost:8080/
flutter analyze
flutter test
flutter build apk --debug --dart-define=API_BASE_URL=http://10.0.2.2:8080/
adb install -r build\app\outputs\flutter-apk\app-debug.apk
```

- El APK necesita el NDK `28.2.13676358` (r28c) que declara Flutter 3.50; si falta, se instala con
  `android sdk install "ndk;28.2.13676358"`.

- Estructura: `config/`, `core/`, `models/`, `services/`, `state/`, `screens/`, `widgets/` y `router/`.
- HTTP con `Dio`, interceptores que añaden el JWT y tratan el `401` de forma global.
- Token y perfil persistidos con `flutter_secure_storage` (`SessionStorage`).
- Material 3 oscuro, localización en español y validaciones compartidas.
- Tiempo real con STOMP (`stomp_dart_client`) sobre `/topic/sesion/{idSesion}` y un refresco periódico
  de respaldo cada 8 s. El JWT viaja en la cabecera `Authorization` del frame `CONNECT`.
- La URL se toma de `API_BASE_URL`; en Android el valor por defecto es `http://10.0.2.2:8080/` y en
  web/escritorio `http://localhost:8080/`.
- Para un teléfono físico en la misma red: `--dart-define=API_BASE_URL=http://<IP-del-PC>:8080/`.
- La API de desarrollo acepta CORS desde cualquier origen (`SecurityConfig`), sin cookies.

Flujo verificado de punta a punta contra la API nueva en Chrome y en el APK instalado en el emulador
Android `Medium_Phone_API_37.0` (API `http://10.0.2.2:8080/`):

1. Login del DJ demo y del asistente; home con paneles según las membresías.
2. El DJ crea y abre una sesión, y comparte el código de 6 caracteres.
3. El asistente ingresa con el código, busca una canción y propone.
4. El DJ aprueba, la votación se abre y el asistente vota.
5. Con dos propuestas empatadas, el DJ abre la ronda de desempate; el asistente vota y el DJ cierra la
   ronda. La ganadora se calcula y se muestra en ambos paneles en tiempo real.
6. El DJ encola, inicia y finaliza la canción; después bloquea a un participante y cierra la sesión. En
   el emulador, el DJ creó y abrió la sesión desde la app, aprobó la propuesta, la encoló, la inició y
   la finalizó, bloqueó al asistente y cerró la sesión desde el panel de sesión.
7. Si un asistente pierde el acceso (sesión cerrada o bloqueo), la app detiene el sondeo y muestra
   «Ya no participas en esta sesión» con un botón para volver al inicio.

`flutter analyze` no reporta problemas y `flutter test` pasa 23/23 (configuración, validadores,
`ApiException`, botones en `Row`/`Wrap`, widgets de estado y transiciones del estado de sesión).

> El APK quedó instalado y probado en el emulador Android `Medium_Phone_API_37.0` contra la API local.
> Queda como comprobación opcional repetir el flujo en un teléfono físico.

## Despliegue en Render (Fase 8)

El despliegue está preparado como Blueprint: `render.yaml` crea la base PostgreSQL 18 y la API Docker en
la misma región (`oregon`). La API usa el perfil `prod` (`application-prod.yml`), que arma la URL JDBC
con las credenciales internas que Render inyecta y escucha en `$PORT`.

### 1. Subir el repositorio

El Blueprint debe estar en la raíz del repositorio Git (`clubbeat-v2/`):

```text
clubbeat-v2/
  render.yaml
  backend/Dockerfile
  ...
```

Si aún no está en GitHub o GitLab, crea el repositorio y sube `clubbeat-v2` como raíz.

### 2. Crear el Blueprint

1. Render Dashboard → **New** → **Blueprint**.
2. Conecta el repositorio y acepta `render.yaml`.
3. Render crea `clubbeat-db` (PostgreSQL 18, plan free) y `clubbeat-api` (Docker, plan free).
4. Al terminar, copia la URL del servicio (`https://clubbeat-api.onrender.com` o la que asigne Render).

### 3. Verificar

```powershell
Invoke-RestMethod https://<servicio>.onrender.com/api/salud
```

Debe devolver `estado: ok` y `baseDeDatos: ok`. En el primer arranque Flyway aplica `V1` y `V2` y crea
`demo@clubbeat.local` / `ClubBeat2026` con la discoteca «ClubBeat Demo».

### 4. Apuntar la app

```powershell
cd clubbeat-v2\app
flutter build apk --release --dart-define=API_BASE_URL=https://<servicio>.onrender.com/
```

Para Flutter web:

```powershell
flutter build web --dart-define=API_BASE_URL=https://<servicio>.onrender.com/
```

El WebSocket se deriva de la misma URL (`wss://<servicio>.onrender.com/ws`).

### 5. Probar el API desde el PC contra la base de Render

Para ejecutar la API en local usando la base de Render, usa la **External Database URL** con
`sslmode=require` (no uses `application-prod.yml` en ese caso):

```powershell
$env:CLUBBEAT_DB_URL="jdbc:postgresql://<host-externo>:5432/clubbeat_v2?sslmode=require"
$env:CLUBBEAT_DB_USER="<usuario>"
$env:CLUBBEAT_DB_PASSWORD="<password>"
cd clubbeat-v2\backend
.\mvnw.cmd spring-boot:run
```

### Variables y CORS

`render.yaml` genera secretos aleatorios para `CLUBBEAT_JWT_SECRET` y `CLUBBEAT_ACCESO_CLAVE`, y
configura `CLUBBEAT_DB_POOL=5`. Para restringir CORS, edita `CLUBBEAT_CORS_ORIGENES` con una lista
separada por comas (por ejemplo, `https://mi-web.onrender.com`). El valor por defecto `*` es aceptable
para esta API porque usa JWT en `Authorization` y no cookies; la app móvil no pasa por CORS.

### Plan free

- El servicio web se suspende tras 15 minutos sin tráfico y tarda ~1 minuto en despertar.
- PostgreSQL free caduca a los 30 días (1 GB, sin backups, 14 días de gracia para pasarlo a pago).
- La cuenta tiene 750 horas de instancia free al mes.
- Antes de una entrega real, pasa la base a un plan pago o exporta un `pg_dump`, y cambia la contraseña
  de la cuenta demo (la migración la crea con `ClubBeat2026`).

## Notas

- La API .NET del legado usa el puerto `5080`; la nueva API usa `8080`.
- La app Android del legado sigue apuntando a `5080`; la app Flutter apunta a `8080`.
- No se renombran ni se mueven archivos del legado.
- El Blueprint `render.yaml` crea PostgreSQL 18 y la API; ver «Despliegue en Render».
- Credenciales demo: `demo@clubbeat.local` / `ClubBeat2026` (hash BCrypt coste 12 en la migración).
