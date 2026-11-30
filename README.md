# GymApp

Aplicación de escritorio para gestionar el gimnasio, desarrollada con Java, Swing, Spring Boot y PostgreSQL.

## Requisitos

- JDK 21 o superior y `JAVA_HOME` configurado.
- Acceso a la base PostgreSQL del gimnasio. Para crear las tablas, ejecuta `database/schema.sql` en una base nueva.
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

## Módulos operativos

- **Membresías:** crea planes, asigna uno a un socio, registra el pago con el medio elegido y permite cancelar conservando su historial.
- **Asistencia:** registra entradas y salidas; solo permite entrada a socios activos con membresía vigente.
- **Rutinas:** asigna entrenador y una secuencia ordenada de ejercicios. El catálogo permite agregar ejercicios desde el módulo.
- Los tres listados usan páginas de 50 filas. `database/migrations/001_integridad_modulos.sql` agrega claves foráneas, reglas e índices a bases existentes; ejecútala una vez después de revisar datos huérfanos, nulos o valores incompatibles, que detendrían la migración sin borrar ni corregir registros.

## Prueba de volumen PostgreSQL

`database/performance_test.sql` genera dentro de una transacción 10,000 socios, membresías y rutinas, 100,000 asistencias y datos asociados; ejecuta `EXPLAIN ANALYZE` con buffers y revierte las filas al final. Ejecútala **solo en una base desechable o de pruebas**:

```bash
psql "$PG_CONNECTION_URI" -v ON_ERROR_STOP=1 -f database/performance_test.sql
```

`PG_CONNECTION_URI` debe usar el formato nativo de PostgreSQL, por ejemplo `postgresql://usuario:contraseña@host:5432/base?sslmode=require` (sin el prefijo `jdbc:`).

Los planes y tiempos que imprime PostgreSQL permiten comparar índices y latencia del servidor; no incluyen la latencia de red ni deben interpretarse como una garantía para otro hardware.
