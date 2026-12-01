# Pruebas de rendimiento con volumen

## Escenario

`database/performance/carga_volumen.sql` genera datos sintéticos con prefijo `PF-` sobre la base de demostración:

| Tabla | Filas |
|---|---:|
| socio | 50 030 |
| asistencia | 1 000 139 |
| membresia | 75 031 |
| pago | 75 031 |
| rutina | 50 005 |
| rutina_ejercicio | 250 019 |
| reserva_clase | 7 032 |

Entorno de medición: PostgreSQL 16 local, Java 21, 4 CPU. Cada operación se ejecuta 3 veces de calentamiento y 20 medidas; se informa la mediana (p50) y el percentil 95 (p95), en milisegundos, **incluyendo JDBC y la construcción de las estructuras**. Contra Render se suma la latencia de red de cada consulta.

## Resultados antes y después de optimizar

| Operación | p50 antes | p50 después | p95 antes | p95 después |
|---|---:|---:|---:|---:|
| Socios · página 1 | 118.0 | 15.5 | 132.7 | 24.7 |
| Socios · buscar "quispe" | 90.4 | 8.8 | 110.0 | 10.9 |
| Socios · código exacto (AVL) | 93.8 | 6.5 | 104.7 | 16.7 |
| Socios · página 500 | 100.8 | 12.0 | 127.4 | 13.5 |
| Asistencia · página 1 (90 días) | 319.9 | 20.7 | 348.5 | 33.6 |
| Asistencia · buscar socio | 212.8 | 27.5 | 258.8 | 28.8 |
| Asistencia · historial RF14 | 0.3 | 0.6 | 0.9 | 1.0 |
| Asistencia · registrar entrada | 2.0 | 1.6 | 3.6 | 3.7 |
| Membresías · página 1 | 126.5 | 5.5 | 134.5 | 6.3 |
| Membresías · RF08 "por_vencer" | 84.4 | 2.5 | 90.3 | 3.4 |
| Rutinas · página 1 | 93.8 | 3.8 | 125.5 | 4.2 |
| Panel de inicio | 94.9 | 54.3 | 110.7 | 72.4 |
| Reservas · cargar clase | 1.9 | 1.9 | 2.7 | 2.7 |

## Estructuras de datos con los 50 030 socios reales

| Medida | AVL | Búsqueda lineal |
|---|---:|---:|
| Construcción | 55–78 ms, 51 056 rotaciones | — |
| Altura | 17 (cota teórica 1.44·log₂n ≈ 22.2) | 50 030 |
| Comparaciones promedio por búsqueda | 14.7 | ≈ 24 986 |
| 10 000 búsquedas | ≈ 18 ms | — |

Un ABB que recibe 3 000 claves ya ordenadas (como llegan de la base) se degenera en una lista: necesita 2 971 comparaciones para hallar la última, frente a 12 del AVL. Esto justifica usar el AVL como índice de socios.

## Hallazgos y cambios

1. **La pantalla de Socios releía toda la tabla y reconstruía el arreglo y el AVL en cada página o búsqueda.** Ahora la instantánea se reutiliza (`SocioService`): se invalida con cualquier alta, edición o baja y caduca a los 30 s por si otro equipo modificó la base. La primera carga sigue costando unos 100 ms con 50 000 socios; las siguientes, entre 6 y 15 ms. La búsqueda por código exacto (`sm-0001`, `pf-0025000`) usa el AVL en O(log n).
2. **La bitácora del AVL acumulaba 7,5 MB de texto por cada reconstrucción.** Ahora conserva solo los eventos recientes (máximo 32 KB).
3. **Las listas paginadas unían todas las filas antes de contarlas.** Asistencia, Membresías y Rutinas cuentan ahora sobre la tabla sola (`NOT MATERIALIZED` + índices `(fecha DESC, id DESC)`) y solo unen socio, plan o entrenador para las 50 filas de la página.
4. **Búsqueda de asistencia por socio.** Primero se buscan los socios que coinciden; si son 2 000 o menos, se pasan como arreglo y PostgreSQL usa el índice `(codigo_socio, fecha)`.
5. **RF08.** Buscar `por_vencer`, `vencida` o `cancelada` se traduce a un rango sobre `fecha_fin`, que usa el índice, en lugar de calcular la vigencia de todas las membresías.
6. **Panel de inicio.** Los conteos de asistencia del día y cobros del mes filtran con `WHERE` sobre columnas indexadas en vez de recorrer las tablas completas.

Pendiente: con un volumen mucho mayor (cientos de miles de socios), la búsqueda de texto libre (`POSITION(... IN LOWER(...))`) sigue recorriendo la tabla de socios. El siguiente paso sería un índice trigram (`pg_trgm`) si el servidor lo permite.

## Cómo repetir la prueba

Solo en una base de pruebas (la prueba inserta y luego borra datos `PF-`):

```powershell
.\mvnw.cmd test "-Dtest=RendimientoVolumenTest" "-Drendimiento=true" "-Dsurefire.failIfNoSpecifiedTests=false"
```

- Opciones: `-Drendimiento.socios=100000` cambia la escala y `-Drendimiento.conservar=true` no borra los datos al terminar.
- El informe queda en `target/rendimiento/informe.md`.

Para ver los planes de ejecución en el servidor:

```bash
psql "$PG_CONNECTION_URI" -f database/performance/carga_volumen.sql
psql "$PG_CONNECTION_URI" -f database/performance/consultas_app.sql
psql "$PG_CONNECTION_URI" -f database/performance/limpieza.sql
```
