# ClubBeat v2 — Spring Boot + Flutter

Proyecto **nuevo y separado** para reimplementar ClubBeat con Spring Boot y Flutter, conservando intacta
la versión anterior que vive en la raíz del repositorio (`src/`, `android/`, `sql/`, `scripts/` y `docs/`).

El plan completo está en [`docs/PLAN_MIGRACION.md`](docs/PLAN_MIGRACION.md).

## Estado

- [x] Plan de migración detallado.
- [x] Fase 0 — entorno y esqueleto.
- [x] Fase 1 — base de datos y entidades.
- [ ] Fase 2 — seguridad y autenticación.
- [ ] Fase 3 — catálogo y administración.
- [ ] Fase 4 — sesiones y participación.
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
  "version": "0.2.0-fase1",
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

## Pruebas y empaquetado

```powershell
cd clubbeat-v2\backend
.\mvnw.cmd test          # 10 pruebas: contexto, /api/salud, esquema e integridad
.\mvnw.cmd package       # genera target\clubbeat-api-0.0.1-SNAPSHOT.jar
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
- Render PostgreSQL se creará cerca del despliegue; las fases 0 y 1 usan PostgreSQL local.
- Credenciales demo: `demo@clubbeat.local` / `ClubBeat2026` (hash BCrypt coste 12 en la migración).
