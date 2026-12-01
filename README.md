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
<<<<<<< HEAD

## Módulos operativos

- **Membresías:** crea planes, asigna uno a un socio, registra el pago con el medio elegido y permite cancelar conservando su historial.
- **Asistencia:** registra entradas y salidas; solo permite entrada a socios activos con membresía vigente.
- **Rutinas:** asigna entrenador y una secuencia ordenada de ejercicios. El catálogo permite agregar ejercicios desde el módulo.
- Los tres listados usan páginas de 50 filas. El bootstrap crea las claves foráneas, reglas e índices faltantes; `database/migrations/001_integridad_modulos.sql` también fuerza columnas obligatorias en instalaciones anteriores. Revisa antes valores nulos o incompatibles: la migración se detendrá sin borrar ni corregir registros.

## Inicialización automática de la base

En cada inicio, la aplicación comprueba las tablas, secuencias, restricciones e índices definidos en `database/schema.sql` y crea los objetos que falten. Si la tabla `socio` está vacía, `database/seed.sql` genera datos sintéticos identificables como demostración: 10,000 socios con membresías, pagos y rutinas, 100,000 asistencias y 50,000 relaciones rutina-ejercicio. La carga se ejecuta una sola vez mientras existan socios y no crea cuentas de acceso.

La carga de demostración está pensada para desarrollo y evaluación. En despliegues con datos reales, desactívala con `GYMAPP_DATABASE_SEED_DEMO_DATA=false`. Los archivos SQL también pueden ejecutarse manualmente en orden: `database/schema.sql` y después `database/seed.sql`.

## Prueba de volumen PostgreSQL

`database/performance_test.sql` genera dentro de una transacción 10,000 socios, membresías y rutinas, 100,000 asistencias y datos asociados; ejecuta `EXPLAIN ANALYZE` con buffers y revierte las filas al final. Ejecútala **solo en una base desechable o de pruebas**:

```bash
psql "$PG_CONNECTION_URI" -v ON_ERROR_STOP=1 -f database/performance_test.sql
```

`PG_CONNECTION_URI` debe usar el formato nativo de PostgreSQL, por ejemplo `postgresql://usuario:contraseña@host:5432/base?sslmode=require` (sin el prefijo `jdbc:`).

Los planes y tiempos que imprime PostgreSQL permiten comparar índices y latencia del servidor; no incluyen la latencia de red ni deben interpretarse como una garantía para otro hardware.
=======
>>>>>>> parent of 8c96a34 (dario enfermo pipipip)
