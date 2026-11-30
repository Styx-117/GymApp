-- Prueba manual para PostgreSQL en una base desechable o de pruebas.
-- Crea 10,000 socios, membresías y rutinas, más 100,000 asistencias; ROLLBACK revierte todo.
-- Ejecutar desde la raíz con: psql "$PG_CONNECTION_URI" -v ON_ERROR_STOP=1 -f database/performance_test.sql
-- No ejecutar contra producción. No mide tiempo de red; EXPLAIN ANALYZE reporta tiempo del servidor.

\timing on
BEGIN;

CREATE TEMP TABLE perf_plan(id_plan integer) ON COMMIT DROP;
WITH alta AS (
    INSERT INTO public.plan(nombre,descripcion,duracion_meses,precio)
    VALUES('PERF-PLAN','Datos temporales para benchmark',12,99.90)
    RETURNING id_plan
)
INSERT INTO perf_plan SELECT id_plan FROM alta;

CREATE TEMP TABLE perf_socios(codigo_socio varchar(20) PRIMARY KEY) ON COMMIT DROP;
WITH altas AS (
    INSERT INTO public.socio(codigo_socio,nombre,apellido,dni,fecha_registro,activo)
    SELECT 'PERF-'||lpad(n::text,8,'0'),'Socio','Benchmark '||n,lpad((10000000+n)::text,8,'0'),CURRENT_TIMESTAMP,true
    FROM generate_series(1,10000) AS g(n)
    RETURNING codigo_socio
)
INSERT INTO perf_socios SELECT codigo_socio FROM altas;

CREATE TEMP TABLE perf_membresias(id_membresia integer,codigo_socio varchar(20)) ON COMMIT DROP;
WITH altas AS (
    INSERT INTO public.membresia(codigo_socio,id_plan,fecha_inicio,fecha_fin,estado)
    SELECT s.codigo_socio,p.id_plan,CURRENT_DATE-(n%365)::integer,
           (CURRENT_DATE-(n%365)::integer+INTERVAL '12 months')::date-1,'ACTIVA'
    FROM (SELECT codigo_socio,row_number() OVER (ORDER BY codigo_socio) n FROM perf_socios) s
    CROSS JOIN perf_plan p
    RETURNING id_membresia,codigo_socio
)
INSERT INTO perf_membresias SELECT id_membresia,codigo_socio FROM altas;

INSERT INTO public.pago(id_membresia,monto,fecha_pago,metodo_pago)
SELECT id_membresia,99.90,CURRENT_DATE,'TARJETA' FROM perf_membresias;

INSERT INTO public.asistencia(codigo_socio,fecha,hora_entrada,hora_salida)
SELECT s.codigo_socio,CURRENT_DATE-(d.dia%90),TIME '07:00'+(d.dia%600)*INTERVAL '1 minute',
       TIME '07:00'+(d.dia%600)*INTERVAL '1 minute'+INTERVAL '45 minutes'
FROM perf_socios s CROSS JOIN generate_series(1,10) AS d(dia);

CREATE TEMP TABLE perf_rutinas(id_rutina integer) ON COMMIT DROP;
WITH altas AS (
    INSERT INTO public.rutina(codigo_socio,nombre,fecha_asignacion,id_entrenador)
    SELECT codigo_socio,'Rutina benchmark',CURRENT_DATE-(row_number() OVER (ORDER BY codigo_socio)%180),NULL
    FROM perf_socios
    RETURNING id_rutina
)
INSERT INTO perf_rutinas SELECT id_rutina FROM altas;

CREATE TEMP TABLE perf_ejercicio(id_ejercicio integer) ON COMMIT DROP;
WITH alta AS (
    INSERT INTO public.ejercicio(nombre,series,repeticiones,descanso_segundos,grupo_muscular)
    VALUES('Ejercicio benchmark',3,12,60,'General')
    RETURNING id_ejercicio
)
INSERT INTO perf_ejercicio SELECT id_ejercicio FROM alta;

INSERT INTO public.rutina_ejercicio(id_rutina,id_ejercicio,orden)
SELECT r.id_rutina,e.id_ejercicio,1 FROM perf_rutinas r CROSS JOIN perf_ejercicio e;

ANALYZE public.socio;
ANALYZE public.membresia;
ANALYZE public.asistencia;
ANALYZE public.rutina;
ANALYZE public.rutina_ejercicio;

EXPLAIN (ANALYZE,BUFFERS)
SELECT id_asistencia,codigo_socio,fecha,hora_entrada,hora_salida
FROM public.asistencia
WHERE codigo_socio='PERF-00005000' AND fecha>=CURRENT_DATE-INTERVAL '90 days'
ORDER BY fecha DESC,id_asistencia DESC LIMIT 50;

EXPLAIN (ANALYZE,BUFFERS)
SELECT count(*) FROM public.membresia
WHERE estado<>'CANCELADA' AND fecha_fin BETWEEN CURRENT_DATE AND CURRENT_DATE+INTERVAL '7 days';

EXPLAIN (ANALYZE,BUFFERS)
SELECT r.id_rutina,re.id_ejercicio,re.orden
FROM public.rutina r LEFT JOIN public.rutina_ejercicio re USING(id_rutina)
WHERE r.codigo_socio='PERF-00005000'
ORDER BY r.fecha_asignacion DESC,r.id_rutina DESC;

ROLLBACK;
\timing off
