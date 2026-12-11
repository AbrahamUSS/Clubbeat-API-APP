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
- [ ] Fase 5 — propuestas, votos y cola.
- [ ] Fase 6 — desempate y tiempo real.
- [ ] Fase 7 — app Flutter.
- [ ] Fase 8 — pruebas, despliegue y documentación.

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
  "version": "0.5.0-fase4",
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

## Pruebas y empaquetado

```powershell
cd clubbeat-v2\backend
.\mvnw.cmd test          # 46 pruebas: contexto, esquema, salud, autenticación, catálogo, sesiones y participación
.\mvnw.cmd package       # genera target\clubbeat-api-0.0.1-SNAPSHOT.jar
```

Con la API en marcha, la verificación real de sesiones se ejecuta con:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File clubbeat-v2\scripts\prueba-fase4.ps1
```

## App Flutter

```powershell
cd clubbeat-v2\app
flutter pub get
flutter run -d chrome    # o un dispositivo Android conectado
flutter analyze
```

## Notas

- La API .NET del legado usa el puerto `5080`; la nueva API usa `8080`.
- La app Android del legado sigue apuntando a `5080`; la app Flutter apuntará a `8080`.
- No se renombran ni se mueven archivos del legado.
- Render PostgreSQL se creará cerca del despliegue; las fases 0 a 4 usan PostgreSQL local.
- Credenciales demo: `demo@clubbeat.local` / `ClubBeat2026` (hash BCrypt coste 12 en la migración).
