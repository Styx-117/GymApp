# GymApp

Aplicación de escritorio para gestionar el gimnasio, desarrollada con Java, Swing, Spring Boot y PostgreSQL.

## Requisitos

- JDK 21 o superior y `JAVA_HOME` configurado.
- Acceso a una base PostgreSQL. Al iniciar la aplicación, se comprueba y completa el esquema con `database/schema.sql`.
- Conexión a Internet para descargar las dependencias de Maven la primera vez.

## Ejecutar en Windows

Desde PowerShell:

```powershell
cd GymApp
.\mvnw.cmd spring-boot:run
```

También puedes abrir esta carpeta en tu editor como proyecto Maven y ejecutar `com.smartfit.gymApp.GymAppApplication`.

La configuración se encuentra en `src/main/resources/application.properties`. Puedes sustituir la conexión mediante las variables `GYMAPP_DB_URL`, `GYMAPP_DB_USER` y `GYMAPP_DB_PASSWORD`. La consulta de DNI utiliza `RENIEC_API_TOKEN`.

## Comprobar el código

```powershell
.\mvnw.cmd "-Dtest=*Test,!GymAppApplicationTests" test
.\mvnw.cmd spring-boot:run
```

Esta selección ejecuta las pruebas unitarias sin iniciar la aplicación ni conectarse a PostgreSQL. `GymAppApplicationTests` comprueba el contexto Spring y requiere la configuración de sus servicios.

## Estructura

- `src/main/java`: código de la aplicación.
- `src/main/resources`: configuración e imágenes.
- `src/test/java`: pruebas del código.
- `pom.xml`: dependencias y compilación.
- `.mvn`, `mvnw` y `mvnw.cmd`: Maven Wrapper.

Maven genera `target` al compilar; esa carpeta se excluye del repositorio.
## Configurar la conexión

Las credenciales **no** se guardan en el repositorio. Usa una de estas dos opciones:

1. Copia `application-local.properties.example` como `application-local.properties` (en la raíz del proyecto) y completa la URL, el usuario, la contraseña y el token de RENIEC. Ese archivo está en `.gitignore`.
2. O define las variables de entorno `GYMAPP_DB_URL`, `GYMAPP_DB_USER`, `GYMAPP_DB_PASSWORD` y `RENIEC_API_TOKEN`.

## Base de datos

- `database/schema.sql`: esquema completo (16 tablas, claves, restricciones e índices). Es idempotente y es la **única** fuente del esquema; Hibernate no lo modifica (`ddl-auto=none`).
- `database/seed.sql`: datos de prueba (30 socios, 6 entrenadores, 10 clases con reservas y lista de espera, 12 equipos, 8 incidencias, planes, membresías, pagos, asistencias, rutinas y auditoría). Solo se cargan si la tabla `socio` está vacía. Desactívalos con `GYMAPP_DATABASE_SEED_DEMO_DATA=false`.
- `database/reset.sql`: **borra todo** el esquema `public` para volver a crearlo desde cero.

En cada inicio la aplicación ejecuta `schema.sql` y después `seed.sql`.

Cuentas de prueba que crea `seed.sql` (cámbialas antes de usar datos reales):

| Usuario      | Contraseña      |
|--------------|-----------------|
| `admin`      | `admin123`      |
| `recepcion`  | `recepcion123`  |
| `entrenador` | `entrenador123` |

### Reiniciar la base desde cero

> ⚠️ Esto elimina todas las tablas y datos de la base configurada.

Desde la aplicación (no necesita `psql`), en PowerShell:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--gymapp.database.reset=true"
```

O manualmente con `psql`:

```bash
psql "$PG_CONNECTION_URI" -v ON_ERROR_STOP=1 -f database/reset.sql -f database/schema.sql -f database/seed.sql
```

`PG_CONNECTION_URI` usa el formato nativo de PostgreSQL, por ejemplo `postgresql://usuario:contraseña@host:5432/base?sslmode=require` (sin el prefijo `jdbc:`).

## Módulos

Implementados: socios, entrenadores, clases, reservas con lista de espera, equipos, incidencias, auditoría, consultas con árboles (ABB/AVL) y agenda semanal.

Trabajo futuro: membresías y pagos, asistencia y rutinas. Sus tablas y datos de prueba ya existen en la base, pero todavía no tienen pantalla.
