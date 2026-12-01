-- =====================================================================
-- GymApp - Plan y tiempo (servidor) de las consultas que ejecuta la app.
-- Ejecutar después de carga_volumen.sql:
--   psql "$URI" -f database/performance/consultas_app.sql
-- Cada bloque es la misma SQL de su DAO con parámetros típicos.
-- =====================================================================
\timing on
\pset pager off

\echo '== 1. Socios: página 1 sin filtro (SocioDAO.buscarPagina) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS (SELECT id_socio,codigo_socio,nombre,apellido,dni,telefono,correo,activo FROM socio
  WHERE POSITION('' IN LOWER(CONCAT_WS(' ',id_socio::text,codigo_socio,nombre,apellido,dni,telefono,correo)))>0),
pagina AS (SELECT * FROM filtrados ORDER BY id_socio LIMIT 50 OFFSET 0)
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) a(n) LEFT JOIN pagina p ON true ORDER BY p.id_socio;

\echo '== 2. Socios: búsqueda por texto "quispe" =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS (SELECT id_socio,codigo_socio,nombre,apellido,dni,telefono,correo,activo FROM socio
  WHERE POSITION('quispe' IN LOWER(CONCAT_WS(' ',id_socio::text,codigo_socio,nombre,apellido,dni,telefono,correo)))>0),
pagina AS (SELECT * FROM filtrados ORDER BY id_socio LIMIT 50 OFFSET 0)
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) a(n) LEFT JOIN pagina p ON true ORDER BY p.id_socio;

\echo '== 3. Asistencia: últimos 90 días, página 1 (AsistenciaDAO.buscarPagina) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS NOT MATERIALIZED (SELECT a.id_asistencia,a.codigo_socio,a.fecha,a.hora_entrada,a.hora_salida
  FROM asistencia a WHERE a.fecha BETWEEN CURRENT_DATE-90 AND CURRENT_DATE),
pagina AS (SELECT f.*,s.nombre||' '||s.apellido socio FROM (SELECT * FROM filtrados ORDER BY fecha DESC,id_asistencia DESC LIMIT 50 OFFSET 0) f
  JOIN socio s USING(codigo_socio))
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) x(n) LEFT JOIN pagina p ON true
ORDER BY p.fecha DESC NULLS LAST,p.id_asistencia DESC;

\echo '== 3b. Asistencia: búsqueda selectiva "pf-00250" (socios como arreglo) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS NOT MATERIALIZED (SELECT a.id_asistencia,a.codigo_socio,a.fecha,a.hora_entrada,a.hora_salida
  FROM asistencia a WHERE a.fecha BETWEEN CURRENT_DATE-90 AND CURRENT_DATE
  AND a.codigo_socio = ANY(ARRAY(SELECT s.codigo_socio FROM socio s WHERE POSITION('pf-00250' IN LOWER(CONCAT_WS(' ',s.codigo_socio,s.nombre,s.apellido)))>0 LIMIT 2001))),
pagina AS (SELECT f.*,s.nombre||' '||s.apellido socio FROM (SELECT * FROM filtrados ORDER BY fecha DESC,id_asistencia DESC LIMIT 50 OFFSET 0) f
  JOIN socio s USING(codigo_socio))
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) x(n) LEFT JOIN pagina p ON true
ORDER BY p.fecha DESC NULLS LAST,p.id_asistencia DESC;

\echo '== 4. Asistencia: historial de un socio (AsistenciaDAO.historial, RF14) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT id_asistencia,codigo_socio,fecha,hora_entrada,hora_salida FROM asistencia
WHERE codigo_socio='PF-0025000' ORDER BY fecha,hora_entrada NULLS FIRST,id_asistencia;

\echo '== 5. Asistencia: comprobaciones al registrar entrada =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT 1 FROM membresia WHERE codigo_socio='PF-0025000' AND estado='ACTIVA' AND CURRENT_DATE BETWEEN fecha_inicio AND fecha_fin LIMIT 1;
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT fecha FROM asistencia WHERE codigo_socio='PF-0025000' AND hora_salida IS NULL LIMIT 1;

\echo '== 6. Membresías: página 1 (MembresiaDAO.buscarPagina) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS NOT MATERIALIZED (SELECT m.id_membresia,m.codigo_socio,m.id_plan,m.fecha_inicio,m.fecha_fin,m.estado FROM membresia m),
pagina AS (SELECT f.id_membresia,f.codigo_socio,s.nombre||' '||s.apellido socio,p.nombre plan,f.fecha_inicio,f.fecha_fin,
  CASE WHEN f.estado='CANCELADA' THEN 'CANCELADA' WHEN f.fecha_fin<CURRENT_DATE THEN 'VENCIDA' WHEN f.fecha_fin<=CURRENT_DATE+7 THEN 'POR_VENCER' ELSE 'ACTIVA' END estado_actual,p.precio
  FROM (SELECT * FROM filtrados ORDER BY fecha_inicio DESC,id_membresia DESC LIMIT 50 OFFSET 0) f JOIN socio s USING(codigo_socio) JOIN plan p USING(id_plan))
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) a(n) LEFT JOIN pagina p ON true
ORDER BY p.fecha_inicio DESC NULLS LAST,p.id_membresia DESC;

\echo '== 6b. Membresías: RF08 "por_vencer" como rango de fechas =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT count(*) FROM membresia m WHERE m.estado<>'CANCELADA' AND m.fecha_fin BETWEEN CURRENT_DATE AND CURRENT_DATE+7;

\echo '== 7. Rutinas: página 1 (RutinaDAO.buscarPagina) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
WITH filtrados AS NOT MATERIALIZED (SELECT r.id_rutina,r.codigo_socio,r.nombre,r.id_entrenador,r.fecha_asignacion FROM rutina r),
pagina AS (SELECT f.id_rutina,f.codigo_socio,s.nombre||' '||s.apellido socio,f.nombre,COALESCE(e.nombre||' '||e.apellido,'Sin asignar') entrenador,f.fecha_asignacion
  FROM (SELECT * FROM filtrados ORDER BY fecha_asignacion DESC,id_rutina DESC LIMIT 50 OFFSET 0) f JOIN socio s USING(codigo_socio) LEFT JOIN entrenador e USING(id_entrenador))
SELECT p.*,(SELECT count(*) FROM filtrados) total FROM (VALUES(1)) x(n) LEFT JOIN pagina p ON true
ORDER BY p.fecha_asignacion DESC NULLS LAST,p.id_rutina DESC;

\echo '== 8. Panel de inicio (DashboardDAO.cargar) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT s.activos,s.inactivos,e.activos,e.inactivos,c.hoy,c.activas,r.confirmadas,r.espera,i.pendientes,i.atendidas,m.proximas,m.vencidas,a.hoy,a.en_sala,p.total
FROM (SELECT count(*) FILTER(WHERE activo) activos,count(*) FILTER(WHERE NOT activo) inactivos FROM socio) s
CROSS JOIN (SELECT count(*) FILTER(WHERE activo) activos,count(*) FILTER(WHERE NOT activo) inactivos FROM entrenador) e
CROSS JOIN (SELECT count(*) FILTER(WHERE activo AND upper(translate(dia_semana,'ÁÉÍÓÚáéíóú','AEIOUaeiou'))='LUNES') hoy,count(*) FILTER(WHERE activo) activas FROM clase) c
CROSS JOIN (SELECT count(*) FILTER(WHERE estado='CONFIRMADA') confirmadas,count(*) FILTER(WHERE estado='LISTA_ESPERA') espera FROM reserva_clase) r
CROSS JOIN (SELECT count(*) FILTER(WHERE estado='PENDIENTE') pendientes,count(*) FILTER(WHERE estado='ATENDIDA') atendidas FROM incidencia) i
CROSS JOIN (SELECT count(*) FILTER(WHERE fin BETWEEN CURRENT_DATE AND CURRENT_DATE+7) proximas,count(*) FILTER(WHERE fin<CURRENT_DATE) vencidas
  FROM (SELECT max(mb.fecha_fin) fin FROM membresia mb JOIN socio so USING(codigo_socio) WHERE so.activo AND mb.estado<>'CANCELADA' GROUP BY mb.codigo_socio) ult) m
CROSS JOIN (SELECT count(*) hoy,count(*) FILTER(WHERE hora_entrada IS NOT NULL AND hora_salida IS NULL) en_sala FROM asistencia WHERE fecha=CURRENT_DATE) a
CROSS JOIN (SELECT COALESCE(sum(monto),0) total FROM pago WHERE fecha_pago BETWEEN date_trunc('month',CURRENT_DATE)::date AND CURRENT_DATE) p;

\echo '== 9. Reservas: cargar una clase con su lista de espera (ReservaDAO) =='
EXPLAIN (ANALYZE, BUFFERS, SUMMARY ON, COSTS OFF)
SELECT r.id_reserva,r.id_clase,r.codigo_socio,r.fecha_reserva,r.estado,r.posicion_lista_espera,concat_ws(' ',s.nombre,s.apellido) socio,s.activo
FROM reserva_clase r LEFT JOIN socio s ON s.codigo_socio=r.codigo_socio
WHERE r.id_clase=(SELECT min(id_clase) FROM clase WHERE nombre LIKE 'PF Clase %');
\timing off
