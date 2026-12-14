# ClubBeat v2 — Plan de migración a Spring Boot + Flutter

**Fecha:** 10 de diciembre de 2026  
**Decisión del usuario:** migrar todo el stack a Spring Boot + Flutter, como **proyecto aparte**, conservando
la versión anterior intacta por si hace falta volver atrás.  
**Modo de trabajo:** plan detallado primero; ejecución por fases con compilación y pruebas al final de cada una.

---

## 0. Resumen ejecutivo

La guía de AlmuerzoYa pide una API Spring Boot en capas (`entity`, `repository`, `dto`, `service`,
`controller`, `security`, `config`), JWT sin estado, BCrypt, endpoints protegidos y una app Flutter con
`config`, `models`, `services` y `screens`, token en almacenamiento seguro y manejo global de 401.

ClubBeat tiene más dominio que la guía: **17 tablas**, **44 procedimientos/funciones** y alrededor de
**35 endpoints**. Por eso la migración no será una copia literal de AlmuerzoYa, sino la misma
**organización por capas** aplicada al dominio real de ClubBeat.

La estrategia es reimplementar el backend en Spring Boot y la app en Flutter, **sin reutilizar el código
.NET/Kotlin**, pero conservando:

- las rutas y los contratos actuales, para que la API nueva sea reconocible;
- las reglas de negocio ya probadas (límites, empates, cierre atómico, autorización);
- los datos demo y los códigos de error, traducidos a `ProblemDetails`;
- el proyecto anterior como respaldo funcional.

**Esfuerzo estimado:** 60–90 horas de desarrollo y pruebas. Es un proyecto de varias sesiones, no una
tarea de una tarde. La versión .NET + Android seguirá funcionando durante toda la migración.

---

## 1. Alcance

### 1.1. Dentro del alcance

| Área | Qué se migra |
|---|---|
| Identidad | Registro, login, perfil, JWT, BCrypt, roles y membresías |
| Catálogo | Discotecas, salas, canciones, asignación DJ → sala |
| Sesiones | Crear, abrir, regenerar código, pausar, reanudar, cerrar, cancelar, liberar |
| Participación | Ingreso por código, salida, listado, bloqueo |
| Propuestas | Crear, listar, votar, aprobar, posponer, rechazar, encolar, iniciar, finalizar, omitir, retirar |
| Desempate | Ronda de 90 s, votos, congelación de candidatas, cierre automático, ganadora |
| Tiempo real | Reemplazo de SignalR por WebSocket/STOMP o polling |
| App | Login, registro, sesión persistente, pantallas de asistente, DJ y administrador |
| Calidad | Pruebas JUnit, Postman, análisis Flutter y compilación del APK |
| Despliegue | Dockerfile, Render, PostgreSQL administrado y variables de entorno |

### 1.2. Fuera del alcance

- Crear AlmuerzoYa o migrar su dominio de pedidos de almuerzo.
- Cambiar las reglas de negocio acordadas para ClubBeat.
- Migrar datos de producción: la v2 arranca con datos demo y un esquema nuevo.
- Mantener el código .NET o Kotlin dentro de la v2. La versión anterior queda como legado.
- Reordenar manualmente la cola: se conserva la decisión actual de que la cola se construye con `ENCOLAR`.

### 1.3. Criterios de la guía que sí se adoptan

| Criterio de la guía | Aplicación en ClubBeat v2 |
|---|---|
| API en capas | Paquetes `entity`, `repository`, `dto`, `service`, `controller`, `security`, `config` |
| JWT firmado con expiración | HS256, `sub`, rol/membresías, 8 h |
| API stateless | Sin sesiones HTTP; `Authorization: Bearer <token>` |
| Contraseñas con BCrypt | BCrypt factor 12 |
| 401 sin token/alterado/vencido | `AuthenticationEntryPoint` + `ProblemDetails` |
| Identidad desde el token | El `IdUsuario` nunca se toma del cuerpo ni de la URL |
| Secretos por variables de entorno | `CLUBBEAT_JWT_SECRET`, `CLUBBEAT_ACCESO_CLAVE`, credenciales de BD |
| Cliente con configuración, modelos, servicios y pantallas | Estructura Flutter equivalente |
| Token en almacenamiento seguro | `flutter_secure_storage` |
| Sesión persistente y 401 global | Lectura del token al iniciar + interceptor Dio |
| Publicación | Dockerfile + Render + PostgreSQL |
| Colección Postman | Carpeta `postman/` con los endpoints y prueba de 401 |

Lo que **no** se copia: las 2 tablas, los 7 endpoints y el dominio de almuerzos. ClubBeat conserva su
modelo y sus reglas.

---

## 2. Separación del proyecto anterior

La versión actual queda exactamente donde está. La nueva vive en `clubbeat-v2/`.

```
Proyecto predeterminado/
├── src/                      # LEGADO: API .NET (no se toca)
├── android/                  # LEGADO: app Kotlin/Compose (no se toca)
├── sql/                      # LEGADO: migraciones SQL Server (no se tocan)
├── scripts/                  # LEGADO: pruebas de humo .NET (no se tocan)
├── docs/                     # LEGADO: documentación actual
└── clubbeat-v2/              # NUEVO
    ├── README.md
    ├── docs/
    │   └── PLAN_MIGRACION.md
    ├── backend/              # Spring Boot + Maven
    ├── app/                  # Flutter
    ├── db/                   # Flyway (si no vive dentro de backend)
    └── postman/              # Colección de pruebas
```

**Reglas de convivencia**

- La API .NET sigue usando el puerto `5080`; la nueva API usará `8080`.
- La app Android actual sigue apuntando a `5080`; la app Flutter apuntará a `8080`.
- No se renombran ni se mueven archivos del legado.
- Si una fase de la v2 falla, el legado sigue siendo la versión demostrable.
- Cuando la v2 esté completa, se decidirá si el legado pasa a una carpeta `legacy/` o se archiva.

---

## 3. Stack y entorno

### 3.1. Versiones objetivo

| Componente | Versión | Estado en el equipo |
|---|---|---|
| Spring Boot | 4.2.x | Se genera con Spring Initializr |
| Java | 27 | Instalado (`java 27.0.1`) |
| Maven | 3.10.0 | Instalado |
| PostgreSQL | 18.7 | Instalado portable en `C:\Users\Abraham Sandoval\AppData\Local\clubbeat`, puerto **5433** |
| Flutter | 3.50.2 stable | Instalado en `C:\Users\Abraham Sandoval\flutter` |
| Dart | 3.14.2 | Instalado con Flutter |
| Android SDK | El que ya usa el proyecto actual | Instalado (accesible como `C:\Android\sdk`) |
| Docker | No requerido para desarrollar | **No instalado** |
| Node/Newman | Opcional para Postman por consola | **No instalado** |
| Git | 2.56.1 | Instalado; repositorio de la v2 inicializado |

> Java 27 está soportado por Spring Initializr (aparece en las versiones disponibles). Si alguna
> dependencia puntual falla, se baja el `maven.compiler.release` a 21 sin cambiar el código.

### 3.2. Prerrequisitos de la Fase 0

1. Instalar **Flutter 3.50.2 stable** y aceptar las licencias de Android:
   ```powershell
   flutter doctor
   flutter doctor --android-licenses
   ```
2. **Base de datos:** elige una de estas dos opciones.
   - **Local (recomendada para desarrollo y pruebas):** instalar PostgreSQL 16–19 (instalador oficial o
     `winget`). Crear:
     - base `clubbeat_v2` para desarrollo;
     - base `clubbeat_v2_test` para pruebas de integración;
     - usuario `clubbeat` con contraseña local, sin superusuario.
   - **Render PostgreSQL:** reutilizar una instancia existente o crear una nueva. Dentro de la instancia,
     crear las bases lógicas `clubbeat_v2` y `clubbeat_v2_test` (Render permite varias bases en una
     misma instancia). Para desarrollo desde tu PC usa la **External Database URL** con
     `sslmode=require`; para el servicio desplegado en Render usa la **Internal Database URL**.
     Revisa la sección 3.5 y las limitaciones del plan gratuito.
3. Instalar **Git** y crear el repositorio de la v2. El legado no tiene Git; la v2 sí debe tenerlo.
4. Verificar:
   ```powershell
   java -version
   mvn -version
   flutter --version
   psql --version
   ```

### 3.3. Dependencias Maven previstas

- `spring-boot-starter-web`
- `spring-boot-starter-security`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-websocket`
- `spring-boot-starter-actuator`
- `flyway-core` + `flyway-database-postgresql`
- `postgresql`
- `jjwt-api`, `jjwt-impl`, `jjwt-jackson`
- `springdoc-openapi-starter-webmvc-ui` (opcional, para Swagger)
- `spring-boot-starter-test`, `spring-security-test`
- `caffeine` (si se implementa rate limit en memoria)

### 3.4. Dependencias Flutter previstas

- `dio` — HTTP con interceptores.
- `flutter_secure_storage` — token en Android Keystore.
- `provider` — estado con `ChangeNotifier` (equivalente al MVVM actual).
- `go_router` — navegación y redirección por estado de sesión.
- `stomp_dart_client` — tiempo real por WebSocket/STOMP.
- `json_annotation` + `json_serializable` + `build_runner` — modelos.
- `intl` — fechas y números.
- `flutter_lints` — análisis estático.

### 3.5. Usar Render PostgreSQL (nueva o existente)

**Sí, se puede.** Puedes crear una PostgreSQL nueva en Render o reutilizar una existente. Spring Boot se
conecta igual que a cualquier PostgreSQL; de hecho, la guía propone Render como destino de publicación.

**¿Cuándo crearla?**

- Si usas el **plan gratuito**, créala cuando estés cerca de desplegar o de la exposición: expira a los
  **30 días** de su creación.
- Para el desarrollo diario conviene una PostgreSQL local; así no dependes de la cuota ni de la latencia
  de Render.
- Si necesitas la base en Render desde el inicio del proyecto, acepta que tendrás que recrearla o pasarla
  a plan pago antes del vencimiento. Exporta con `pg_dump` antes de la fecha límite.
- Para la entrega final, una base pagada elimina la expiración y los límites de 1 GB.

**Antes de reutilizarla, revisa:**

1. En Render Dashboard → base de datos → *Info*, confirma que está **Available**.
2. Revisa la **fecha de creación**. En el plan gratuito, la base **expira 30 días después de crearla**;
   hay 14 días de gracia para pasarla a un plan pago y, después, Render la elimina. Una base pagada no
   expira.
3. Si la instancia contiene datos de otra aplicación, **no apuntes Flyway a esa base**. Crea una base
   lógica nueva dentro de la misma instancia; así no mezclas esquemas ni datos.

**Crear las bases lógicas**

Render permite varias bases dentro de una misma instancia. Desde tu PC, con la *External Database URL*:

```powershell
psql "postgresql://USUARIO:PASSWORD@HOST_EXTERNO:5432/postgres?sslmode=require" `
  -c "CREATE DATABASE clubbeat_v2;"

psql "postgresql://USUARIO:PASSWORD@HOST_EXTERNO:5432/postgres?sslmode=require" `
  -c "CREATE DATABASE clubbeat_v2_test;"
```

**Configurar Spring Boot**

Render entrega una URL con formato `postgresql://...`; Spring necesita formato JDBC:

```properties
CLUBBEAT_DB_URL=jdbc:postgresql://HOST:5432/clubbeat_v2?sslmode=require
CLUBBEAT_DB_USER=USUARIO
CLUBBEAT_DB_PASSWORD=PASSWORD
```

- Usa la **Internal Database URL** desde el web service de Render (misma región): menor latencia y red
  privada.
- Usa la **External Database URL** desde tu PC: siempre con `sslmode=require`.
- Flyway crea las tablas en el primer arranque. Mantén `spring.flyway.enabled=true` y
  `spring.jpa.hibernate.ddl-auto=validate`. **Nunca** actives `flyway.clean` contra Render.

**Limitaciones del plan gratuito que afectan la entrega**

| Límite | Consecuencia |
|---|---|
| Una sola PostgreSQL gratuita por workspace | No puedes tener una instancia free para dev y otra para test |
| 1 GB de almacenamiento | Suficiente para el proyecto, pero sin margen para datos grandes |
| Expira a los 30 días | Para la exposición, verifica la fecha o pasa a plan pago |
| Sin backups | Exporta con `pg_dump` antes de una demo importante |
| Sin connection pooling administrado | Configura un pool pequeño en HikariCP (`maximum-pool-size`) |
| Mantenimiento y reinicios | Puede haber cortes breves; no dependas de ella para una demo en vivo sin respaldo |

**Recomendación:** usa Render para el despliegue y una PostgreSQL local para desarrollo y pruebas.
Si prefieres no instalar nada, puedes desarrollar contra Render, pero las pruebas de integración serán
más lentas y compartirán la base con la aplicación. En ese caso, usa `clubbeat_v2_test` como base
separada dentro de la misma instancia.

**Seguridad:** no escribas la URL ni la contraseña en el repositorio. Usa variables de entorno y, si
quieres, restringe el acceso externo con la *IP allowlist* de Render.

---

## 4. Arquitectura del backend

### 4.1. Paquetes

Se adopta la organización literal de la guía, con subpaquetes por dominio donde haga falta.

```
com.sandoval.clubbeat
├── ClubBeatApplication.java
├── config/
│   ├── SecurityConfig.java
│   ├── WebSocketConfig.java
│   ├── JacksonConfig.java
│   ├── OpenApiConfig.java
│   └── RateLimitConfig.java
├── security/
│   ├── JwtService.java
│   ├── JwtAuthenticationFilter.java
│   ├── UsuarioPrincipal.java
│   ├── RestAuthenticationEntryPoint.java
│   ├── RestAccessDeniedHandler.java
│   └── PasswordConfig.java
├── entity/
│   ├── Usuario.java
│   ├── Discoteca.java
│   ├── Sala.java
│   ├── Membresia.java
│   ├── SesionMusical.java
│   ├── Participacion.java
│   ├── Cancion.java
│   ├── Propuesta.java
│   ├── Voto.java
│   ├── ColaMusical.java
│   ├── HistorialReproduccion.java
│   ├── HistorialDecisionesDJ.java
│   ├── DJSala.java
│   ├── ConfiguracionPropuesta.java
│   ├── DesempateRonda.java
│   ├── DesempateCandidata.java
│   └── DesempateVoto.java
├── repository/
│   ├── UsuarioRepository.java
│   ├── DiscotecaRepository.java
│   ├── SalaRepository.java
│   ├── MembresiaRepository.java
│   ├── SesionMusicalRepository.java
│   ├── ParticipacionRepository.java
│   ├── CancionRepository.java
│   ├── PropuestaRepository.java
│   ├── VotoRepository.java
│   ├── ColaMusicalRepository.java
│   ├── HistorialReproduccionRepository.java
│   ├── HistorialDecisionesDJRepository.java
│   ├── DJSalaRepository.java
│   ├── ConfiguracionPropuestaRepository.java
│   ├── DesempateRondaRepository.java
│   ├── DesempateCandidataRepository.java
│   └── DesempateVotoRepository.java
├── dto/
│   ├── auth/
│   ├── catalogo/
│   ├── sesion/
│   ├── propuesta/
│   ├── desempate/
│   └── comun/
├── service/
│   ├── AuthService.java
│   ├── CatalogoService.java
│   ├── MembresiaService.java
│   ├── SesionService.java
│   ├── ParticipacionService.java
│   ├── CancionService.java
│   ├── PropuestaService.java
│   ├── DecisionService.java
│   ├── DesempateService.java
│   └── CodigoAccesoService.java
├── controller/
│   ├── SaludController.java
│   ├── AuthController.java
│   ├── CatalogoController.java
│   ├── SesionController.java
│   ├── CancionController.java
│   ├── PropuestaController.java
│   └── DesempateController.java
├── realtime/
│   ├── SesionWebSocketController.java
│   └── SesionNotificador.java
├── scheduler/
│   └── DesempateVencidoScheduler.java
└── exception/
    ├── CodigoError.java
    ├── DomainException.java
    └── GlobalExceptionHandler.java
```

### 4.2. Responsabilidades

| Capa | Responsabilidad | No debe hacer |
|---|---|---|
| `entity` | Mapeo JPA de las 17 tablas | Reglas de negocio ni llamadas HTTP |
| `repository` | Consultas, bloqueos y proyecciones | Decidir permisos |
| `dto` | `record` de entrada/salida con validaciones | Exponer entidades JPA |
| `service` | Reglas, transacciones, autorización fina | Conocer `HttpServletRequest` |
| `controller` | Rutas, códigos HTTP, validación de entrada | Reglas de negocio |
| `security` | Autenticación JWT y 401/403 | Autorización de dominio |
| `config` | Beans, CORS, WebSocket, OpenAPI, rate limit | Lógica de negocio |
| `exception` | Errores de dominio → `ProblemDetails` | Capturar `Throwable` sin criterio |

### 4.3. Convenciones

- Java 27, `record` para DTO, `var` local cuando aclare.
- Bean Validation (`@NotBlank`, `@Email`, `@Size`, `@Min`) en los DTO de entrada.
- Fechas con `Instant` y `OffsetDateTime`; todo en UTC.
- Enums de estado como `enum` Java + `@Enumerated(EnumType.STRING)`.
- Nombres de tablas y columnas en `snake_case`; el esquema SQL se escribe en minúsculas.
- Servicios transaccionales con `@Transactional`; lectura con `@Transactional(readOnly = true)`.
- Bloqueos pesimistas con `@Lock(LockModeType.PESSIMISTIC_WRITE)` donde el legado usaba
  `UPDLOCK, HOLDLOCK`.
- Errores de negocio con `DomainException(CodigoError)`; nunca `ResponseStatusException` disperso.
- Sin lógica de negocio en controladores ni en entidades.

---

## 5. Modelo de datos

### 5.1. Tablas (17)

| # | Tabla | Origen | Notas |
|---|---|---|---|
| 1 | `usuario` | 01 | Credenciales, `es_administrador_general`, `activo` |
| 2 | `discoteca` | 01 | Nombre, dirección, activa |
| 3 | `sala` | 01 | Única por discoteca, alcance compuesto |
| 4 | `membresia` | 01 | Rol `DJ` o `ADMIN_DISCOTECA`, única por usuario/discoteca/rol |
| 5 | `sesion_musical` | 01 | Estado, fechas, hash y expiración del código |
| 6 | `participacion` | 01 | Estado `ACTIVA`/`RETIRADA`/`BLOQUEADA` |
| 7 | `cancion` | 01 | Catálogo global, sin audio |
| 8 | `propuesta` | 01 | Estado y estado de votación |
| 9 | `voto` | 01 | Único por propuesta/participación |
| 10 | `cola_musical` | 01 | Orden por sesión, una en reproducción |
| 11 | `historial_reproduccion` | 01 | Auditoría de inicio/fin |
| 12 | `historial_decisiones_dj` | 01 | Auditoría de acciones del DJ |
| 13 | `configuracion_propuesta` | 05 | Límites: 3 propuestas, 60 s, 90 s de desempate |
| 14 | `desempate_ronda` | 05 | Ronda por sesión, estado y cierre previsto |
| 15 | `desempate_candidata` | 05 | Propuestas congeladas de la ronda |
| 16 | `desempate_voto` | 05 | Único por ronda/participación |
| 17 | `dj_sala` | 07 | Asignación explícita DJ → sala con historial |

### 5.2. Conversión SQL Server → PostgreSQL

| SQL Server | PostgreSQL |
|---|---|
| `int IDENTITY` | `integer generated by default as identity` |
| `bigint IDENTITY` | `bigint generated by default as identity` |
| `nvarchar(n)` | `varchar(n)` |
| `datetime2(3)` | `timestamptz(3)` |
| `bit` | `boolean` |
| `varbinary(64)` | `bytea` |
| `SYSUTCDATETIME()` | `now()` (con `timestamptz`) |
| Índice único filtrado | Índice único parcial con `WHERE` |
| `THROW 5xxxx` | `DomainException` en el servicio |
| Trigger `tr_Sesion_ValidarDJ` | Validación en `SesionService` + FK/constraints |
| Vista `vw_ClasificacionPropuestas` | Consulta/proyección en `PropuestaRepository` |
| Rol `ClubBeatApp` + `DENY` | Usuario de aplicación con permisos mínimos |

**Índices y restricciones que se conservan**

- Una sola sesión `ACTIVA`/`PAUSADA` por sala:
  ```sql
  create unique index ux_sesion_sala_ocupada
    on sesion_musical (id_sala)
    where estado in ('ACTIVA', 'PAUSADA');
  ```
- Una sola canción en reproducción por sesión:
  ```sql
  create unique index ux_cola_una_reproduccion
    on cola_musical (id_sesion)
    where estado = 'REPRODUCIENDO';
  ```
- Un voto por propuesta/participación y un voto por ronda/participación.
- Una propuesta por canción y sesión.
- Una membresía por usuario/discoteca/rol.
- Un DJ activo por sala (`dj_sala` con índice parcial).
- `ck_propuesta_apertura`: `estado_votacion = 'CERRADA' OR estado = 'APROBADA'`.

### 5.3. Migraciones Flyway

La v2 usa una base nueva, así que no necesita replicar los 8 scripts del legado uno a uno. Se consolidan
para que el esquema sea legible desde el primer día:

```
backend/src/main/resources/db/migration/
├── V1__esquema_base.sql          # 17 tablas, PK, FK, checks, índices y vista
├── V2__datos_iniciales.sql       # configuración 3/60/90 + discoteca/sala demo
└── V3__...                       # cambios futuros, siempre aditivos
```

- `V1` debe incluir comentarios que indiquen de qué script legado proviene cada bloque.
- `V2` crea `configuracion_propuesta` con una fila y los datos demo de discoteca/sala.
- El usuario demo se crea con un hash BCrypt conocido (coste 12) o con un `DataInitializer` solo para
  el perfil `dev`. Preferible el hash fijo en el seed para que la base quede reproducible.
- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate nunca crea ni modifica el esquema.
- `spring.flyway.enabled=true` y `baseline-on-migrate=false` en una base vacía.

### 5.4. Datos demo

| Dato | Valor |
|---|---|
| Discoteca | `ClubBeat Demo` |
| Sala | `Sala Principal` |
| Administrador | `demo@clubbeat.local` / `ClubBeat2026` |
| Membresía | `ADMIN_DISCOTECA` en la discoteca demo |

El DJ de prueba se crea registrándose y asignándole el rol desde el panel admin, igual que hoy.

---

## 6. Porte de las reglas de negocio

El legado concentra las reglas en 42 procedimientos y 2 funciones. En la v2 esas reglas viven en los
servicios Java. Esta es la correspondencia:

| Grupo | Procedimientos/funciones del legado | Servicio Java |
|---|---|---|
| Identidad | `sp_UsuarioRegistrar`, `sp_UsuarioCredenciales`, `sp_UsuarioPerfil` | `AuthService` |
| Membresías | `sp_MembresiaAsignar`, `sp_MembresiaAsignarAutorizada`, `sp_MembresiaDesactivar` | `MembresiaService` |
| Catálogo | `sp_DiscotecaListar`, `sp_SalaListar`, `sp_SalaCrear` | `CatalogoService` |
| DJ → sala | `sp_DJSalaAsignar`, `sp_DJSalaAsignarInterno`, `sp_DJSalaDesasignar`, `sp_DJSalaListar`, `sp_DJSalasDeDJ` | `MembresiaService` |
| Sesiones | `sp_SesionCrear`, `Abrir`, `Pausar`, `Reanudar`, `RegenerarCodigo`, `Cerrar`, `Cancelar`, `Consultar`, `Listar`, `Liberar` | `SesionService` |
| Autorización de sesión | `fn_AdministraDiscoteca`, `fn_EsDJResponsable` | `SesionService` + repositorios |
| Participación | `sp_ParticipacionIngresar`, `Salir`, `Listar`, `Bloquear` | `ParticipacionService` |
| Canciones | `sp_CancionBuscar`, `sp_CancionCrear` | `CancionService` |
| Propuestas | `sp_ProponerCancion`, `sp_PropuestaCrear`, `sp_PropuestaListar`, `sp_PropuestaHistorial`, `sp_PropuestaObtener` | `PropuestaService` |
| Votos | `sp_Votar` | `PropuestaService` |
| Decisiones y cola | `sp_GestionarPropuestaDJ` | `DecisionService` |
| Desempate | `sp_DesempateAbrir`, `Votar`, `Cerrar`, `CerrarVencidas`, `Consultar` | `DesempateService` |
| Código de acceso | Lógica HMAC en la API .NET | `CodigoAccesoService` |

### 6.1. Reglas que deben quedar idénticas

- **Registro:** correo normalizado (trim + minúsculas), único; contraseña fuerte; BCrypt 12.
- **Login:** mismo mensaje y mismo 401 para correo inexistente o contraseña incorrecta; sin filtrar
  existencia por latencia (hash señuelo).
- **JWT:** `sub`, `nombre`, `correo`, `admin_general` y una entrada `membresia` por discoteca con
  formato `idDiscoteca|rol|idMembresia`; 8 h de vigencia.
- **Código de acceso:** 6 caracteres, alfabeto sin ambigüedades, HMAC-SHA256 con secreto del servidor,
  vigencia configurable (240 min), rotación y texto claro devuelto una sola vez.
- **Sesión:** solo el DJ responsable la opera. El admin de la discoteca puede liberarla si está
  abandonada, pero no crearla ni operarla.
- **Sala ocupada:** una sola sesión `ACTIVA`/`PAUSADA` por sala; el conflicto responde 409.
- **Participación:** ingreso idempotente; un bloqueado no entra; un retirado puede reactivarse;
  el código en pausa no acepta ingresos nuevos.
- **Propuestas:** máximo 3 por participante y sesión; 60 s entre propuestas; una propuesta por canción
  y sesión; los límites se leen de `configuracion_propuesta`, nunca del cliente.
- **Votos:** solo propuestas `APROBADA` con `estado_votacion='ABIERTA'`; un voto por participante.
- **Decisiones:** transiciones válidas; motivo obligatorio para `POSPONER`, `RECHAZAR`, `OMITIR`;
  auditoría en `historial_decisiones_dj`; `ENCOLAR` cierra la votación; `INICIAR` exige una sola
  reproducción; `FINALIZAR`/`OMITIR` cierran el historial.
- **Desempate:** se abre con las propuestas empatadas; estas se congelan (`CERRADA`); 90 s; un voto
  por participante y ronda; cierre automático cada 5 s; si persiste el empate gana la más antigua;
  la ganadora queda `APROBADA` y el DJ la encola manualmente.
- **Cierre:** una sola transacción limpia historial, cola, propuestas, participaciones y código.
- **Liberación:** misma limpieza atómica; deja la sesión en `CANCELADA` e invalida el código.

### 6.2. Concurrencia

- `@Transactional` con `isolation = Isolation.READ_COMMITTED` por defecto.
- Bloqueo pesimista en la sesión para abrir, votar, proponer, decidir, cerrar y liberar:
  ```java
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from SesionMusical s where s.idSesion = :id")
  Optional<SesionMusical> buscarParaActualizar(@Param("id") Integer id);
  ```
- Los índices únicos parciales son la última defensa; se traducen a 409.
- El cierre y la liberación se ejecutan en una sola transacción; los eventos se emiten **después** del
  commit.
- El worker de desempate actualiza solo rondas `ABIERTA` vencidas, de forma idempotente.

### 6.3. Errores

Se conserva el formato `ProblemDetails` y los códigos del legado:

```
type: https://clubbeat/errores/{codigo}
title: mensaje legible
status: HTTP
detail: contexto
```

| HTTP | Códigos representativos |
|---|---|
| 400 | `contrasena_corta`, `contrasena_debil`, `nombre_invalido`, `accion_invalida`, `motivo_requerido`, `sql_52022`, `sql_52023`, `sql_52024` |
| 401 | `no_autorizado` |
| 403 | `prohibido`, `sql_51003`, `sql_51008`, `sql_52021`, `sql_52025`, `sql_52027`, `sql_52106`, `sql_52030` |
| 404 | `sesion_inexistente`, `sql_52020`, `sql_52105` |
| 409 | `correo_duplicado`, `sql_51006`, `sql_51007`, `sql_51009`, `sql_52026`, `sql_52101`, `sql_52102`, `sql_52107`, `sql_52108`, `sql_52109`, `sql_52111`, `sql_52033` |
| 429 | `sql_52103` (rate limit o espera entre propuestas) |

`CodigoError` será un `enum` con `codigo`, `status` y `titulo`. `GlobalExceptionHandler` traduce
`DomainException`, errores de validación, `DataIntegrityViolationException` y errores inesperados.

---

## 7. API REST

### 7.1. Endpoints

Se conservan las rutas actuales para facilitar la comparación y el porte de la app.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/api/salud` | Público | Estado de la API y la base |
| POST | `/api/auth/registro` | Público | Crea cuenta y devuelve token (201) |
| POST | `/api/auth/login` | Público | Valida credenciales y emite JWT |
| GET | `/api/auth/yo` | Token | Perfil y membresías |
| GET | `/api/discotecas` | Token | Discotecas con membresía activa |
| GET | `/api/discotecas/{id}/salas` | Token | Salas de la discoteca |
| POST | `/api/discotecas/{id}/salas` | Admin | Crea sala (201) |
| GET | `/api/discotecas/{id}/sesiones` | Token | Sesiones de la discoteca |
| POST | `/api/discotecas/{id}/miembros` | Admin | Asigna `DJ` o `ADMIN_DISCOTECA` |
| GET | `/api/discotecas/{id}/dj-salas` | Admin | DJs y salas asignadas |
| POST | `/api/discotecas/{id}/salas/{idSala}/dj` | Admin | Asigna DJ a sala |
| DELETE | `/api/discotecas/{id}/salas/{idSala}/dj` | Admin | Quita DJ de sala |
| GET | `/api/dj/salas` | DJ | Salas del DJ autenticado |
| POST | `/api/sesiones` | DJ | Programa una sesión |
| GET | `/api/sesiones/{id}` | Token | Detalle, contadores y mi participación |
| POST | `/api/sesiones/{id}/abrir` | DJ | Activa y devuelve el código una vez |
| POST | `/api/sesiones/{id}/codigo` | DJ | Regenera el código |
| POST | `/api/sesiones/{id}/pausar` | DJ | Pausa (204) |
| POST | `/api/sesiones/{id}/reanudar` | DJ | Reanuda (204) |
| POST | `/api/sesiones/{id}/cerrar` | DJ | Cierre atómico |
| POST | `/api/sesiones/{id}/cancelar` | DJ | Cancela una programada |
| POST | `/api/sesiones/{id}/liberar` | Admin | Libera una sesión abandonada (204) |
| POST | `/api/sesiones/ingresar` | Token | Canjea el código (idempotente) |
| DELETE | `/api/sesiones/{id}/participacion` | Token | Sale de la sesión |
| GET | `/api/sesiones/{id}/participantes` | Token | Lista participantes |
| POST | `/api/sesiones/{id}/participantes/{id}/bloquear` | DJ | Bloquea asistente |
| GET | `/api/canciones?texto=&limite=` | Token | Busca canciones (máx. 100) |
| POST | `/api/canciones` | Token | Alta con deduplicación |
| GET | `/api/sesiones/{id}/propuestas` | Token | Ranking, votos y empates |
| POST | `/api/sesiones/{id}/propuestas` | Participante | Propone canción |
| POST | `/api/sesiones/{id}/propuestas/{id}/votos` | Participante | Vota propuesta aprobada |
| POST | `/api/sesiones/{id}/propuestas/{id}/decision` | DJ | Acción del DJ |
| GET | `/api/sesiones/{id}/decisiones` | DJ/Admin | Historial auditado |
| POST | `/api/sesiones/{id}/desempate` | DJ | Abre la ronda de 90 s |
| GET | `/api/sesiones/{id}/desempate` | Token | Última ronda, votos y ganadora |
| POST | `/api/sesiones/{id}/desempate/{ronda}/votos` | Participante | Vota en la ronda |
| POST | `/api/sesiones/{id}/desempate/{ronda}/cerrar` | DJ | Cierra antes de tiempo |
| WS | `/ws` | Token | STOMP: `/topic/sesion/{id}` |

**Total:** 37 endpoints REST + 1 WebSocket.

### 7.2. Contratos

- Peticiones y respuestas con `record` y nombres JSON en `camelCase`, igual que hoy.
- Fechas ISO-8601 en UTC.
- Listas con `Page`/`Slice` solo donde haga falta; el legado devuelve listas completas y se conserva.
- `201 Created` con `Location` en registros y altas.
- `204 No Content` en operaciones sin cuerpo.
- `ProblemDetails` en todos los errores.

### 7.3. Documentación

- `springdoc-openapi` en `/swagger-ui.html` y `/v3/api-docs` (solo en dev).
- Anotaciones mínimas; los DTO documentan el contrato.
- La colección Postman se mantiene como entrega independiente.

---

## 8. Seguridad

### 8.1. Diseño

```
Request
  └─ JwtAuthenticationFilter
       ├─ sin header Authorization → continúa sin autenticar
       ├─ token inválido/vencido → 401 ProblemDetails
       └─ token válido → UsuarioPrincipal + authorities
  └─ SecurityFilterChain
       ├─ /api/auth/**, /api/salud, /ws/** → permitAll (WS valida en CONNECT)
       └─ resto → authenticated
```

- `SessionCreationPolicy.STATELESS`.
- CSRF deshabilitado (API con token).
- CORS configurado por variable de entorno.
- `RestAuthenticationEntryPoint` → 401 `no_autorizado`.
- `RestAccessDeniedHandler` → 403 `prohibido`.
- `@PreAuthorize` para roles gruesos (`ADMIN_DISCOTECA`, `DJ`).
- La autorización fina (¿es el DJ responsable?, ¿administra esta discoteca?) se revalida en el servicio
  contra la base, igual que el legado. El token solo aporta identidad.

### 8.2. JWT

- HS256 con secreto de al menos 32 caracteres, obligatorio por variable de entorno.
- Claims: `sub` (id usuario), `nombre`, `correo`, `admin_general`, `membresia` (lista).
- Emisor y audiencia configurables.
- Expiración 8 h; sin refresh token en la primera versión.
- `ClockSkew` 30 s.
- El token de WebSocket viaja en la cabecera `Authorization` del frame `CONNECT`; si el cliente no puede,
  se acepta `?access_token=` solo en `/ws`, como en SignalR.

### 8.3. Contraseñas y códigos

- BCrypt factor 12.
- Validación de contraseña: longitud mínima y complejidad, con mensajes claros.
- Código de acceso: HMAC-SHA256 con secreto distinto del JWT; nunca se guarda en claro.
- Comparación en tiempo constante.

### 8.4. Rate limit

- Filtro propio en memoria (Caffeine o `ConcurrentHashMap` con ventana fija) o Bucket4j.
- Límites por IP: autenticación 20/min, canje de códigos 10/min en producción; 60/min en dev.
- Configurable por `application.yml` y variables de entorno.
- Responde 429 `sql_52103`.

### 8.5. Secretos

- `CLUBBEAT_JWT_SECRET`, `CLUBBEAT_ACCESO_CLAVE`, `CLUBBEAT_DB_URL`, `CLUBBEAT_DB_USER`,
  `CLUBBEAT_DB_PASSWORD`.
- `.env.example` con valores de ejemplo; `.env` en `.gitignore`.
- En Render, variables de entorno del servicio; nunca en el repositorio.
- La aplicación **no arranca** si falta un secreto o mide menos de 32 caracteres.

---

## 9. Tiempo real

SignalR es exclusivo de .NET. Para Flutter se reemplaza por **WebSocket + STOMP**, que es la opción
nativa de Spring y tiene cliente Dart.

### 9.1. Diseño

- Endpoint: `/ws` (con SockJS opcional).
- Broker simple en memoria: `/topic`.
- El cliente se conecta con `Authorization: Bearer <token>` en el frame `CONNECT`.
- Se suscribe a `/topic/sesion/{idSesion}`.
- En `SUBSCRIBE`, un `ChannelInterceptor` valida contra la base que el usuario puede ver esa sesión
  (DJ responsable, admin de la discoteca o participante activo). Si no, rechaza la suscripción.
- Los eventos se publican **después** del commit, igual que hoy.

### 9.2. Eventos

| Evento | Payload |
|---|---|
| `sesionActualizada` | `{ idSesion, estado }` |
| `participacionCambiada` | `{ idSesion, evento, idParticipacion, idUsuario }` |
| `propuestaCreada` | `{ idSesion, idPropuesta, estado }` |
| `votoRegistrado` | `{ idSesion, idPropuesta, estado }` |
| `propuestaActualizada` | `{ idSesion, idPropuesta, estado }` |
| `desempateAbierto` | `{ idSesion, idRonda }` |
| `votoDesempate` | `{ idSesion, idRonda }` |
| `desempateCerrado` | `{ idSesion, idRonda }` |

### 9.3. Plan B

Si `stomp_dart_client` da problemas con la versión de Flutter/Android, la app usa **polling cada 3–5 s**
sobre los mismos endpoints. La UI se diseña con una interfaz `SesionRealtimeService` para cambiar de
implementación sin tocar pantallas.

---

## 10. App Flutter

### 10.1. Estructura

```
app/lib/
├── main.dart
├── config/
│   ├── app_config.dart          # URL base por --dart-define
│   └── theme.dart               # Material 3
├── core/
│   ├── api_client.dart          # Dio + interceptores
│   ├── auth_interceptor.dart    # Bearer + 401 global
│   ├── api_exception.dart       # ProblemDetails → mensaje
│   └── validators.dart
├── models/
│   ├── auth_models.dart
│   ├── catalogo_models.dart
│   ├── sesion_models.dart
│   ├── propuesta_models.dart
│   └── desempate_models.dart
├── services/
│   ├── auth_service.dart
│   ├── catalogo_service.dart
│   ├── sesion_service.dart
│   ├── propuesta_service.dart
│   ├── desempate_service.dart
│   ├── realtime_service.dart
│   └── session_storage.dart     # flutter_secure_storage
├── state/
│   ├── auth_state.dart
│   ├── catalogo_state.dart
│   ├── sesion_state.dart
│   ├── propuesta_state.dart
│   └── desempate_state.dart
├── screens/
│   ├── splash/
│   ├── auth/
│   │   ├── login_screen.dart
│   │   └── registro_screen.dart
│   ├── home/
│   │   └── home_screen.dart
│   ├── asistente/
│   │   ├── ingresar_screen.dart
│   │   ├── propuestas_screen.dart
│   │   └── desempate_screen.dart
│   ├── dj/
│   │   ├── panel_screen.dart
│   │   ├── moderacion_screen.dart
│   │   └── cola_screen.dart
│   └── admin/
│       ├── salas_screen.dart
│       ├── miembros_screen.dart
│       └── sesiones_screen.dart
├── widgets/
│   ├── app_scaffold.dart
│   ├── estado_vacio.dart
│   ├── error_banner.dart
│   └── cuenta_regresiva.dart
└── router/
    └── app_router.dart
```

### 10.2. Flujo de autenticación

1. Al abrir, `SplashScreen` lee el token de `flutter_secure_storage`.
2. Si no hay token → `/login`.
3. Si hay token → `GET /api/auth/yo`.
   - 200 → guarda perfil y va a `/home`.
   - 401 → borra token y va a `/login`.
4. Login/registro guardan `token` y `perfil` en almacenamiento seguro.
5. Cualquier respuesta 401 en cualquier petición:
   - el interceptor borra el token,
   - notifica al `AuthState`,
   - `go_router` redirige a `/login` con un mensaje «La sesión expiró».
6. Logout manual: borra token, cierra WebSocket y va a `/login`.

### 10.3. Configuración de la URL

```powershell
# Emulador Android
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080/

# Teléfono físico en la misma red
flutter run --dart-define=API_BASE_URL=http://192.168.1.50:8080/

# Render
flutter run --dart-define=API_BASE_URL=https://clubbeat-api.onrender.com/
```

Para desarrollo local, el manifiesto Android habilita `usesCleartextTraffic`. En producción solo HTTPS.

### 10.4. Pantallas y equivalencia con la app actual

| Pantalla actual (Kotlin) | Pantalla Flutter | Funciones |
|---|---|---|
| `LoginScreen` / `RegistroScreen` | `login_screen` / `registro_screen` | Credenciales, errores claros, URL configurable |
| `HomeScreen` | `home_screen` | Discotecas, roles, acceso a paneles |
| `AsistenteScreen` | `ingresar_screen` + `propuestas_screen` | Código, proponer, votar, ranking |
| `DjPanelScreen` | `panel_screen` + `moderacion_screen` + `cola_screen` | Abrir, código, pausar, moderar, encolar, desempate |
| `AdminScreen` | `salas_screen` + `miembros_screen` + `sesiones_screen` | Salas, membresías, DJ → sala, liberar |

### 10.5. Retos complementarios

La guía pide al menos dos retos extra. En ClubBeat se eligen estos, que ya existen o son naturales:

- **Ranking en vivo** por WebSocket (equivalente al resumen del día).
- **Filtros** pendientes / aprobadas / en cola / historial.
- **Aviso de expiración del token** leyendo `exp`.
- **Búsqueda** de canciones por título o artista.
- **Cuenta regresiva** del desempate de 90 s.

Con el ranking en vivo y la búsqueda se cumple el requisito; los demás suman.

---

## 11. Pruebas y calidad

### 11.1. Backend

- **Unitarias:** servicios con Mockito, reglas de transición, validaciones y cálculo de empates.
- **Integración:** `@SpringBootTest` + `MockMvc` contra PostgreSQL `clubbeat_v2_test`, con Flyway.
  No se usa H2 para integración porque los índices parciales y algunas consultas no son fieles.
- **Sin Testcontainers:** Docker no está instalado. Se usa una base local dedicada y limpieza por
  transacción o `TRUNCATE` controlado.
- **Contratos:** pruebas de 401 sin token, token alterado y token vencido.
- **Concurrencia:** dos votos simultáneos, dos aperturas de sesión en la misma sala, doble cierre.

### 11.2. Porte de las 120 verificaciones

Los scripts `prueba-fase1.ps1` (38) y `prueba-fase2.ps1` (82) se adaptan a la API nueva:

- URL base configurable (por defecto `http://localhost:8080`).
- Ajustes de límites vía SQL contra PostgreSQL (`psql`) en lugar de `sqlcmd`.
- Mismas aserciones y mismos códigos de error.
- Se ejecutan contra `clubbeat_v2_test`, no contra la base de desarrollo.

**Criterio:** 120/120 en verde antes de considerar terminada la Fase 6.

### 11.3. Postman

- `postman/ClubBeat.postman_collection.json`.
- `postman/ClubBeat.postman_environment.json` con `baseUrl` y `token`.
- Carpetas: Auth, Catálogo, Sesiones, Participación, Propuestas, Desempate, Errores.
- Script de login que guarda el token en variable.
- Prueba explícita de 401 sin token.
- `newman` opcional si se instala Node.

### 11.4. Flutter

- `flutter analyze` sin errores.
- `flutter test` para modelos, validadores y estados.
- Prueba manual en emulador y en teléfono físico.
- `flutter build apk --release` como entrega.

### 11.5. Puertas de calidad por fase

Cada fase termina solo si:

1. `mvn test` pasa.
2. `mvn package` compila sin advertencias relevantes.
3. Flyway migra una base vacía sin errores.
4. Los endpoints de la fase responden y están cubiertos por Postman o JUnit.
5. La documentación de la fase está actualizada.

---

## 12. Fases de ejecución

### Fase 0 — Entorno y esqueleto

**Objetivo:** proyecto nuevo que arranca y responde `/api/salud`.

- Instalar Flutter 3.50.2, PostgreSQL 16+ y Git.
- Crear `backend/` con Spring Initializr:
  - Group: `com.sandoval`
  - Artifact: `clubbeat-api`
  - Package: `com.sandoval.clubbeat`
  - Java: 27 (o 21)
  - Dependencias: Web, Security, Data JPA, Validation, PostgreSQL, Flyway, WebSocket.
- Configurar `application.yml` y `application-dev.yml`.
- Crear bases `clubbeat_v2` y `clubbeat_v2_test`.
- Implementar `SaludController` y `GlobalExceptionHandler` base.
- Configurar OpenAPI.
- `.gitignore`, `.env.example`, README de arranque.

**Hecho cuando:** `mvn spring-boot:run` arranca, Flyway ve la base vacía, `GET /api/salud` devuelve
`estado=ok` y la conexión a PostgreSQL.

**Estado:** completada el 2026-12-10. Evidencia: PostgreSQL 18.7 local en el puerto 5433 con
`clubbeat_v2` y `clubbeat_v2_test`; Flyway aplicó `V1__inicial.sql`; `mvnw test` pasa 2/2;
`GET /api/salud` responde `estado=ok` y `baseDeDatos=ok`; Swagger UI en
`/swagger-ui/index.html`; app Flutter creada en `app/` y `flutter analyze` sin problemas; primer
commit `b78cec5`.

### Fase 1 — Esquema, entidades y repositorios

**Objetivo:** el modelo completo existe y Hibernate lo valida.

- Escribir `V1__esquema_base.sql` con las 17 tablas, constraints, índices parciales y vista.
- Escribir `V2__datos_iniciales.sql` con configuración y datos demo.
- Crear las 17 entidades JPA y los repositorios.
- Mapear enums y fechas UTC.
- Prueba de contexto y `ddl-auto=validate`.
- Prueba de integridad: constraints e índices únicos.

**Hecho cuando:** `mvn test` levanta el contexto contra PostgreSQL y las restricciones rechazan los
casos duplicados esperados.

**Estado:** completada el 2026-12-10. Evidencia: Flyway aplica `V1__esquema_base.sql` (17 tablas más
`flyway_schema_history`, vista de clasificación) y `V2__datos_iniciales.sql` (configuración 3/60/90,
`ClubBeat Demo`/`Sala Principal` y administrador demo con BCrypt); 17 entidades JPA y 17 repositorios
con `ddl-auto=validate`; `mvnw test` pasa 10/10, incluidas pruebas que rechazan voto duplicado,
propuesta repetida, dos sesiones activas en la misma sala, votos cruzados entre sesiones y votación
abierta en propuesta no aprobada.

### Fase 2 — Seguridad y autenticación

**Objetivo:** registro, login y perfil con JWT.

- `SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, entry point y access denied.
- `AuthService`, `AuthController`, DTO y validaciones.
- BCrypt 12, correo normalizado, hash señuelo.
- `GET /api/auth/yo`.
- Rate limit de autenticación.
- Pruebas: registro, login, correo duplicado, contraseña débil, 401 sin token, token alterado.

**Hecho cuando:** Postman obtiene token y `GET /api/auth/yo` responde; sin token devuelve 401
`ProblemDetails`.

**Estado:** completada el 2026-12-10. Evidencia: `JwtService` HS256 con emisor, audiencia, `jti`,
vigencia y claims de identidad/membresías; `JwtAuthenticationFilter`, entry point y access denied que
responden `ProblemDetails`; `AuthService`/`AuthController` con BCrypt coste 12, correo normalizado,
hash señuelo y validaciones del legado; rate limit por IP en registro/login (`429` + `Retry-After`);
`mvnw test` pasa 24/24 (registro, login demo con membresía, correo duplicado, contraseña débil/corta,
correo inválido, nombre vacío, cuenta desactivada, 401 sin token, token alterado y token vencido).
Verificado contra la API real en `http://localhost:8080`: registro `201` con `Location:
/api/auth/yo`, `GET /api/auth/yo` `200`, sin token `401 ProblemDetails` con
`WWW-Authenticate: Bearer`, token alterado `401`, duplicado `409` y contraseña débil `400`.

### Fase 3 — Catálogo, salas, membresías y DJ → sala

**Objetivo:** el administrador gestiona su discoteca.

- `CatalogoService` y `MembresiaService`.
- Discotecas, salas, alta de sala, sesiones por discoteca.
- Asignación de membresías y de DJ a salas.
- `GET /api/dj/salas`.
- Autorización de administrador revalidada contra la base.
- Pruebas de sala duplicada, sala ajena y DJ sin sala.

**Hecho cuando:** el admin crea una sala, asigna un DJ a una sala y el DJ ve solo sus salas.

**Estado:** completada el 2026-12-10. Evidencia: `CatalogoService` (discotecas visibles, salas con
`sesionesEnCurso`, alta de sala, sesiones de la discoteca) y `MembresiaService` (asignación de
`DJ`/`ADMIN_DISCOTECA`, DJ → sala, desasignación e historial), con autorización de administrador
revalidada contra la base mediante `AutorizacionService`. Se conservan las rutas y el contrato del
legado, incluidos `idMembresiaDJ`, `idUsuarioDJ`, `nombreDJ` y `correoDJ`; `mvnw test` pasa 34/34
con pruebas de sala duplicada (`sql_52033`), sala ajena (`sql_52032`), DJ sin sala (`sql_52031`),
asignación/desasignación y `GET /api/dj/salas` filtrando por usuario. Verificado contra la API real
en `http://localhost:8080`: el admin crea una sala, asigna un DJ y el DJ solo ve su sala.

### Fase 4 — Sesiones, código de acceso y participación

**Objetivo:** abrir una sesión y que los asistentes entren con código.

- `SesionService`, `CodigoAccesoService`, `ParticipacionService`.
- Crear, abrir, regenerar, pausar, reanudar, cancelar, cerrar y liberar.
- Ingreso idempotente, salida, listado y bloqueo.
- Cierre atómico y liberación administrativa.
- Notificador abstracto (aún sin WebSocket).
- Pruebas de transiciones, sala ocupada, código vencido, bloqueado y cierre.

**Hecho cuando:** las 38 verificaciones de sesiones, adaptadas, están en verde.

**Estado:** completada el 2026-12-10. Evidencia: `SesionService` conserva las transiciones del
legado (programar, abrir, regenerar, pausar, reanudar, cancelar, cerrar y liberar) y serializa cada
cambio con bloqueo pesimista; `CodigoAccesoService` genera 6 caracteres del alfabeto sin ambigüedad
con HMAC-SHA256, vigencia de 240 minutos y normalización de espacios, guiones y mayúsculas;
`ParticipacionService` implementa ingreso idempotente y reingreso desde `RETIRADA`, salida, listado
y bloqueo. El cierre y la liberación limpian en una sola transacción historial, cola, propuestas,
ronda de desempate y participaciones, y anulan el hash y la expiración del código. El notificador
`SesionNotifier` queda como interfaz con implementación no-op después del commit, lista para
WebSocket/STOMP en la Fase 6. Se añadió límite de 10 intentos por minuto y por IP para
`POST /api/sesiones/ingresar` (`429` con `Retry-After`). `mvnw test` pasa 46/46 con pruebas de alta,
transiciones inválidas, sala ocupada (`sql_52026`), código vencido (`sql_52023`), sesión no activa
(`sql_52024`), bloqueo (`sql_52025`), permisos (`sql_52021`), ingreso idempotente/reingreso y cierre
atómico. Verificado contra la API real en `http://localhost:8080` con
`clubbeat-v2/scripts/prueba-fase4.ps1`: 62/62 comprobaciones, incluidas las 38 del legado adaptadas.

### Fase 5 — Canciones, propuestas, votos y decisiones

**Objetivo:** el flujo musical completo.

- `CancionService` con deduplicación y búsqueda.
- `PropuestaService`: crear, listar, votar, ranking y empates.
- `DecisionService`: aprobar, posponer, rechazar, encolar, iniciar, finalizar, omitir y retirar.
- Auditoría de decisiones.
- Límites leídos de `configuracion_propuesta`.
- Eventos de notificación después del commit.
- Pruebas de límites, voto duplicado, transición inválida, motivo obligatorio y cola.

**Hecho cuando:** un asistente propone, vota y el DJ encola; la auditoría queda registrada.

**Estado:** completada el 2026-12-12. Evidencia: `CancionService` busca por título o artista con
límite máximo de 100 y deduplica por título, artista y versión sin distinguir mayúsculas (alta nueva
`201`/`esNueva=true`, existente `200`/`esNueva=false`, validaciones `cancion_requerida` y
`sql_52120`). `PropuestaService` aplica los límites de `configuracion_propuesta` (3 propuestas por
participante, intervalo de 60 s), rechaza canciones ya propuestas y calcula el ranking por votos con
desempate estable por fecha e id, marcando `empate` cuando hay más de una propuesta con el mismo
total. `DecisionService` reproduce las transiciones de `sp_GestionarPropuestaDJ`, exige motivo en
`POSPONER`, `RECHAZAR` y `OMITIR`, mantiene una sola canción `REPRODUCIENDO` por sesión, construye la
cola con `MAX(orden)+1`, cierra el historial de reproducción y audita cada decisión con DJ, estados,
motivo y fecha. Los eventos `propuestaActualizada` se emiten después del commit. `mvnw test` pasa
50/50 con pruebas de límites, voto duplicado, transición inválida, motivo obligatorio, cola, una sola
reproducción y auditoría. La verificación real con `clubbeat-v2/scripts/prueba-fase5.ps1` cubre el
flujo completo contra la API en `http://localhost:8080`; el script usa `psql` solo para ajustar y
restaurar el intervalo entre propuestas.

### Fase 6 — Desempate, cierre automático y tiempo real

**Objetivo:** la ronda de 90 s y la actualización en vivo.

- `DesempateService`: abrir, votar, cerrar, consultar y cerrar vencidas.
- Congelación de candidatas.
- `@Scheduled(fixedDelay=5000)` para el cierre automático.
- WebSocket/STOMP con autenticación y validación de suscripción.
- Eventos después del commit.
- Pruebas de empate, voto duplicado, cierre automático y ganadora más antigua.

**Hecho cuando:** las verificaciones de desempate (apertura, votos, congelación, cierre manual y
automático y ganadora más antigua) están en verde y el panel recibe eventos en vivo.

**Estado:** completada el 2026-12-12. Evidencia: `DesempateService` abre la ronda con el empate más
alto entre propuestas `APROBADA`/`ABIERTA` (o con los ids indicados por el DJ), exige al menos dos
candidatas, las congela en `EstadoVotacion=CERRADA`, registra un voto por participante y resuelve la
ganadora por votos o, si persiste el empate, por `fechaPropuesta` e `idPropuesta`; la ganadora no se
encola automáticamente. `DesempateController` conserva las cuatro rutas del legado y sus códigos
(`52105`, `52021`, `52107`–`52111`). `DesempateProgramado` cierra las rondas vencidas cada cinco
segundos y `SesionService` cierra las rondas abiertas al cerrar la sesión. `SesionNotifierStomp`
publica `EventoSesion` en `/topic/sesion/{id}` después del commit, y `WebSocketConfig` autentica el JWT
en el frame `CONNECT` y revalida el acceso real antes de aceptar cada `SUBSCRIBE`. `mvnw test` pasa
54/54, incluidas las pruebas de apertura, congelación, voto duplicado, cierre manual/automático,
ganadora más antigua, cierre de sesión y entrega STOMP de punta a punta. La verificación real con
`clubbeat-v2/scripts/prueba-fase6.ps1` cubre 66/66 comprobaciones contra la API en
`http://localhost:8080`; el script usa `psql` solo para ajustar y restaurar la duración de la ronda
durante la comprobación del cierre automático.

### Fase 7 — App Flutter

**Objetivo:** app completa contra la API nueva.

- Proyecto Flutter con estructura `config/core/models/services/state/screens/widgets/router`.
- `Dio` + interceptores + manejo global de 401.
- `flutter_secure_storage` y sesión persistente.
- Login, registro, home, asistente, DJ y admin.
- WebSocket/STOMP o polling.
- Diseño Material 3.
- Pruebas de modelos y estados; `flutter analyze`.

**Hecho cuando:** el APK se instala en un teléfono y permite login, ingreso por código, propuesta,
voto, moderación y desempate contra la API nueva.

**Estado (14 de diciembre de 2026):** completada. El APK se compiló, se instaló en el emulador Android
`Medium_Phone_API_37.0` y el flujo completo se verificó contra la API nueva.

- Estructura completa (`config`, `core`, `models`, `services`, `state`, `screens`, `widgets`,
  `router`) con Material 3 oscuro, textos en español y `GlobalMaterialLocalizations`.
- `ApiClient` sobre `Dio` con JWT, `ProblemDetails` y `401` global; `SessionStorage` con
  `flutter_secure_storage`; `AuthState` restaura la sesión al arrancar.
- Servicios y estados para catálogo, sesión/participación, propuestas/votos, desempate y tiempo real.
  El canal STOMP usa el JWT en el frame `CONNECT` y se apoya en un sondeo de respaldo cada 8 s.
- Pantallas de login, registro, home por rol, ingreso por código, sesión del asistente, panel del DJ,
  panel de sesión y administración de salas, membresías y DJ.
- El panel del DJ solo permite abrir sesiones en las salas donde el usuario es DJ real, y las tarjetas
  sin DJ se marcan como «Sin DJ».
- Correcciones de runtime detectadas en la validación: `minimumSize` de los botones para evitar
  `BoxConstraints forces an infinite width`, controladores de texto de los diálogos (no se disponen
  antes de cerrar) y estado sin acceso cuando el asistente pierde la participación.
- La API de desarrollo acepta CORS desde cualquier origen para poder usar Flutter web.
- `flutter analyze` limpio y `flutter test` 23/23, incluida la transición a «sin acceso» cuando la API
  responde 403 `sql_52021`.
- Flujo E2E en Chrome contra la API: login, código, propuesta, aprobación, voto, empate, desempate,
  voto de desempate, cierre de ronda, encolado, inicio/fin de canción, bloqueo y cierre de sesión.
- APK `app-debug.apk` compilado con `API_BASE_URL=http://10.0.2.2:8080/` e instalado en el emulador
  Android `Medium_Phone_API_37.0`. En el dispositivo se validaron login de asistente y DJ, ingreso con
  código, propuesta y voto, desempate y resultado, tarjeta «Ya no participas» tras el cierre, creación
  y apertura de sesión desde el panel del DJ, aprobación, encolado, inicio/fin de canción, bloqueo de
  participante y cierre de sesión.
- El build requiere el NDK `28.2.13676358` (r28c) que declara Flutter 3.50; el SDK lo descarga con
  `android sdk install "ndk;28.2.13676358"`.
- Queda como comprobación opcional repetir el flujo en un teléfono físico.

### Fase 8 — Pruebas, despliegue y entrega

**Objetivo:** entrega reproducible.

- Suite JUnit y Postman completa.
- Dockerfile multi-stage.
- Render Web Service + PostgreSQL.
- Variables de entorno y CORS.
- `render.yaml` opcional.
- README, manual de usuario, guion de exposición y capturas.
- Build del APK release.

**Hecho cuando:** la API responde en Render, el APK funciona contra Render y la colección Postman
pasa los 37 endpoints y el caso 401.

**Estado (14 de diciembre de 2026):** infraestructura de despliegue preparada y validada en local.

- `backend/Dockerfile` multi-stage con Maven + JDK 27 y runtime JRE 27 sin root.
- `render.yaml` con PostgreSQL 18 free y web service Docker en `oregon`; la API toma host, puerto,
  base, usuario y contraseña con `fromDatabase`, y genera los secretos JWT y de acceso.
- Perfil `prod` (`application-prod.yml`): URL JDBC interna, pool reducido, `$PORT`,
  `forward-headers-strategy` y logs INFO.
- CORS configurable con `CLUBBEAT_CORS_ORIGENES` (lista separada por comas o `*`).
- Verificado en local con el perfil `prod` contra PostgreSQL 18: `/api/salud` responde
  `baseDeDatos: ok` y el preflight CORS acepta los orígenes configurados y rechaza el resto.
- Pendiente: crear el Blueprint en una cuenta de Render, comprobar la URL pública, generar el APK
  release contra ella y ejecutar la colección Postman. El build de la imagen Docker se hará en Render
  porque este equipo no tiene Docker instalado.

---

## 13. Despliegue

### 13.1. Dockerfile

```dockerfile
# Build
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Runtime
FROM eclipse-temurin:27-jre
WORKDIR /app
RUN groupadd --system --gid 1001 clubbeat \
    && useradd --system --uid 1001 --gid clubbeat --home-dir /app clubbeat
COPY --from=build /app/target/clubbeat-api-*.jar app.jar
USER clubbeat
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+ExitOnOutOfMemoryError", "-XX:+UseSerialGC", "-jar", "app.jar"]
```

### 13.2. Render

- `render.yaml` en la raíz del repositorio (`clubbeat-v2/`).
- PostgreSQL 18 free y web service Docker free en la misma región (`oregon`).
- Variables relevantes:
  - `SPRING_PROFILES_ACTIVE=prod`
  - `CLUBBEAT_DB_HOST`, `CLUBBEAT_DB_PORT`, `CLUBBEAT_DB_NAME`, `CLUBBEAT_DB_USER` y
    `CLUBBEAT_DB_PASSWORD` (desde `fromDatabase`)
  - `CLUBBEAT_JWT_SECRET` y `CLUBBEAT_ACCESO_CLAVE` (generados por Render)
  - `CLUBBEAT_DB_POOL=5` y `CLUBBEAT_DB_POOL_MIN=1`
  - `CLUBBEAT_CORS_ORIGENES` (opcional; lista separada por comas o `*`)
- `spring.jpa.hibernate.ddl-auto=validate`.
- `spring.flyway.enabled=true`.
- `server.port=${PORT:...}`.
- Health check: `/api/salud`.
- Desde fuera de Render, usar la External Database URL con `sslmode=require` en `CLUBBEAT_DB_URL`.

### 13.3. Alternativa local

- API en `0.0.0.0:8080`.
- PostgreSQL local.
- Teléfono y PC en la misma red.
- `API_BASE_URL` con la IP local.

### 13.4. Consideraciones de Render

- El servicio web free se suspende tras 15 minutos sin tráfico; la primera petición puede tardar ~1
  minuto. Para la exposición, ábrelo antes o usa un plan pago.
- PostgreSQL free caduca a los 30 días (1 GB, sin backups, 14 días de gracia). Para una entrega real,
  pásalo a un plan pago o exporta un `pg_dump`.
- La cuenta tiene 750 horas de instancia free al mes; un servicio encendido todo el mes casi las agota.
- La base demo se crea con `demo@clubbeat.local` / `ClubBeat2026`; cambia esa contraseña antes de un
  uso real.
- Guardar la colección Postman y el APK como respaldo offline.

---

## 14. Riesgos y mitigaciones

| Riesgo | Impacto | Mitigación |
|---|---|---|
| Portar 44 procedimientos es más trabajo del previsto | Alto | Fases por dominio, pruebas desde la Fase 2 y legado como respaldo |
| Flutter no está instalado | Alto | Instalarlo en Fase 0 y validar `flutter doctor` antes de escribir pantallas |
| PostgreSQL no está instalado | Alto | Instalarlo en Fase 0; sin Docker, usar base local dedicada |
| SignalR no existe en Spring | Medio | STOMP + plan B de polling |
| Mapeo JPA de claves compuestas | Medio | Conservar constraints en la BD y usar relaciones simples donde alcance |
| Diferencias de comportamiento entre SQL Server y PostgreSQL | Medio | Pruebas de integración contra PostgreSQL real; no confiar solo en H2 |
| Secretos filtrados | Alto | Variables de entorno, `.env.example`, `.gitignore`, validación al arrancar |
| Falta de Git | Medio | Instalarlo en Fase 0 y versionar la v2 desde el primer commit |
| La PostgreSQL gratuita de Render expira a los 30 días | Alto | Verificar la fecha antes de la entrega; exportar con `pg_dump` y pasar a plan pago si hace falta |
| El alcance crece con mejoras nuevas | Medio | Congelar el alcance en las reglas actuales; las mejoras van a una fase posterior |
| Tiempo de la exposición | Medio | El legado sigue demostrable; la v2 se presenta solo cuando esté completa |

---

## 15. Esfuerzo estimado

| Fase | Estimación |
|---|---|
| Fase 0 — entorno y esqueleto | 3–5 h |
| Fase 1 — esquema, entidades y repositorios | 8–12 h |
| Fase 2 — seguridad y autenticación | 6–8 h |
| Fase 3 — catálogo y administración | 6–8 h |
| Fase 4 — sesiones y participación | 10–14 h |
| Fase 5 — propuestas, votos y decisiones | 12–16 h |
| Fase 6 — desempate y tiempo real | 10–14 h |
| Fase 7 — app Flutter | 15–20 h |
| Fase 8 — pruebas, despliegue y entrega | 8–12 h |
| **Total** | **78–109 h** |

El rango es amplio porque depende de la familiaridad con Spring y Flutter. La ruta corta es priorizar
el flujo principal (auth → sesión → propuesta → voto → desempate) y dejar el panel admin para el final.

---

## 16. Criterios de éxito

- [x] La API nueva arranca contra PostgreSQL y Flyway crea las 17 tablas.
- [x] Registro, login y `/api/auth/yo` funcionan con JWT y BCrypt.
- [x] Sin token, con token alterado o vencido, los endpoints protegidos responden 401.
- [x] El administrador crea salas, asigna DJ y libera sesiones abandonadas.
- [x] El DJ programa, abre, pausa, reanuda, cierra y cancela sus sesiones.
- [ ] Los asistentes ingresan con código, proponen, votan y participan en el desempate.
- [ ] El desempate dura 90 s, se cierra solo y la ganadora se encola manualmente.
- [ ] El cierre y la liberación son atómicos y no dejan estados a medias.
- [ ] Los eventos en vivo llegan por WebSocket/STOMP (o polling como respaldo).
- [ ] Las 120 verificaciones adaptadas están en verde.
- [ ] La app Flutter se instala en un teléfono y opera contra la API.
- [ ] El 401 global borra el token y vuelve al login.
- [ ] La colección Postman cubre los 37 endpoints y el caso 401.
- [ ] La API está publicada en Render y el APK funciona contra ella.
- [ ] README, manual y guion de exposición actualizados.

---

## 17. Próximo paso

Antes de escribir código, confirmar estos valores por defecto:

1. **Base de datos:** PostgreSQL 16+ (recomendado, alineado con la guía y Render).
2. **Tiempo real:** WebSocket + STOMP (recomendado), con polling como respaldo.
3. **Java:** 27 (ya instalado) o 21 LTS (más conservador).
4. **Ubicación:** `clubbeat-v2/` dentro del proyecto actual, con el legado intacto.

Con esas confirmaciones, la Fase 0 consiste en instalar Flutter/PostgreSQL/Git, generar el proyecto
Spring Boot, crear las bases y dejar `/api/salud` respondiendo. No se tocará ningún archivo del legado.
