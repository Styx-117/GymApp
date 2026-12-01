-- =====================================================================
-- GymApp - Carga de volumen para pruebas de rendimiento
--
-- Inserta datos sintéticos con prefijo PF- (socios PF-0000001...). No
-- toca los datos reales ni los de seed.sql y se borra con limpieza.sql.
-- ¡Úsalo solo en una base de pruebas!
--
-- Escala (por defecto 50 000 socios). Para cambiarla:
--   PGOPTIONS='-c gymapp.perf_socios=100000' psql "$URI" -f database/performance/carga_volumen.sql
--
-- Con N socios genera aproximadamente:
--   N socios · N membresías + N/2 renovaciones · pagos de cada una
--   20·N asistencias (último año) · N rutinas · 5·N filas rutina_ejercicio
--   N/100 entrenadores · 20 ejercicios · 200 clases con reservas y lista de espera
-- =====================================================================

SELECT set_config('gymapp.perf_socios',
       COALESCE(NULLIF(current_setting('gymapp.perf_socios', true), ''), '50000'), false);

BEGIN;

DO $carga$
DECLARE
    n integer := current_setting('gymapp.perf_socios')::integer;
BEGIN
    IF EXISTS (SELECT 1 FROM public.socio WHERE codigo_socio LIKE 'PF-%') THEN
        RAISE NOTICE 'Ya existen datos PF-. Ejecuta limpieza.sql antes de volver a cargar.';
        RETURN;
    END IF;

    INSERT INTO public.plan (nombre, descripcion, duracion_meses, precio) VALUES
        ('PF Mensual', 'Plan de prueba de rendimiento', 1, 99.90),
        ('PF Anual',   'Plan de prueba de rendimiento', 12, 999.00);

    INSERT INTO public.entrenador (nombre, apellido, especialidad, telefono, activo)
    SELECT 'PF Entrenador', lpad(g::text, 5, '0'), 'Rendimiento', '900000000', true
    FROM generate_series(1, greatest(n / 100, 10)) g;

    INSERT INTO public.ejercicio (nombre, series, repeticiones, descanso_segundos, grupo_muscular)
    SELECT 'PF Ejercicio ' || lpad(g::text, 2, '0'), 3, 10 + g % 5, 60, 'Rendimiento'
    FROM generate_series(1, 20) g;

    INSERT INTO public.socio (codigo_socio, nombre, apellido, dni, telefono, correo, fecha_registro, activo)
    SELECT 'PF-' || lpad(g::text, 7, '0'),
           (ARRAY['Ana','Luis','María','José','Rosa','Carlos','Lucía','Jorge','Elena','Pedro'])[g % 10 + 1],
           (ARRAY['Quispe','Flores','Huamán','Rojas','Torres','Vargas','Castro','Mendoza','Ramos','Cruz'])[(g / 10) % 10 + 1]
               || ' ' || lpad(g::text, 7, '0'),
           (90000000 + g)::text, '9' || lpad((g % 100000000)::text, 8, '0'),
           'pf' || g || '@prueba.pe',
           CURRENT_TIMESTAMP - (g % 730) * INTERVAL '1 day',
           g % 20 <> 0
    FROM generate_series(1, n) g;

    -- Membresía actual (1 a 12 meses) y, para la mitad, una anterior ya vencida.
    INSERT INTO public.membresia (codigo_socio, id_plan, fecha_inicio, fecha_fin, estado)
    SELECT s.codigo_socio, p.id_plan, x.inicio,
           (x.inicio + make_interval(months => p.duracion_meses))::date - 1,
           CASE WHEN x.g % 50 = 0 THEN 'CANCELADA' ELSE 'ACTIVA' END
    FROM (SELECT codigo_socio, substr(codigo_socio, 4)::integer AS g FROM public.socio WHERE codigo_socio LIKE 'PF-%') s
    CROSS JOIN LATERAL (SELECT s.g AS g, CURRENT_DATE - (s.g % 400) AS inicio,
                               CASE WHEN s.g % 3 = 0 THEN 'PF Anual' ELSE 'PF Mensual' END AS plan) x
    JOIN public.plan p ON p.nombre = x.plan;

    INSERT INTO public.membresia (codigo_socio, id_plan, fecha_inicio, fecha_fin, estado)
    SELECT m.codigo_socio, m.id_plan, m.fecha_inicio - 400, m.fecha_inicio - 371, 'ACTIVA'
    FROM public.membresia m
    WHERE m.codigo_socio LIKE 'PF-%' AND substr(m.codigo_socio, 4)::integer % 2 = 0;

    INSERT INTO public.pago (id_membresia, monto, fecha_pago, metodo_pago)
    SELECT m.id_membresia, p.precio, m.fecha_inicio,
           (ARRAY['TARJETA','EFECTIVO','TRANSFERENCIA'])[m.id_membresia % 3 + 1]
    FROM public.membresia m JOIN public.plan p USING (id_plan)
    WHERE m.codigo_socio LIKE 'PF-%';

    -- 20 visitas por socio repartidas en el último año; todas con salida.
    INSERT INTO public.asistencia (codigo_socio, fecha, hora_entrada, hora_salida)
    SELECT s.codigo_socio,
           CURRENT_DATE - 1 - ((s.g * 7 + v * 17) % 365),
           TIME '06:00' + ((s.g + v * 37) % 840) * INTERVAL '1 minute',
           TIME '06:00' + ((s.g + v * 37) % 840 + 45 + v % 60) * INTERVAL '1 minute'
    FROM (SELECT codigo_socio, substr(codigo_socio, 4)::integer AS g FROM public.socio WHERE codigo_socio LIKE 'PF-%') s
    CROSS JOIN generate_series(1, 20) v;

    INSERT INTO public.rutina (codigo_socio, nombre, fecha_asignacion, id_entrenador)
    SELECT s.codigo_socio, 'PF Rutina ' || (s.g % 7), CURRENT_DATE - (s.g % 180), e.id_entrenador
    FROM (SELECT codigo_socio, substr(codigo_socio, 4)::integer AS g FROM public.socio WHERE codigo_socio LIKE 'PF-%') s
    JOIN (SELECT id_entrenador, row_number() OVER (ORDER BY id_entrenador) - 1 AS k,
                 count(*) OVER () AS total
          FROM public.entrenador WHERE nombre = 'PF Entrenador') e
      ON e.k = s.g % e.total;

    INSERT INTO public.rutina_ejercicio (id_rutina, id_ejercicio, orden)
    SELECT r.id_rutina, e.id_ejercicio, o
    FROM public.rutina r
    CROSS JOIN generate_series(1, 5) o
    JOIN (SELECT id_ejercicio, row_number() OVER (ORDER BY id_ejercicio) - 1 AS k
          FROM public.ejercicio WHERE nombre LIKE 'PF Ejercicio %') e
      ON e.k = (r.id_rutina + o * 3) % 20
    WHERE r.codigo_socio LIKE 'PF-%';

    -- 200 clases de 25 cupos: 25 confirmadas + 10 en lista de espera cada una.
    INSERT INTO public.clase (nombre, id_entrenador, dia_semana, hora_inicio, hora_fin, cupo_maximo, cupo_actual, activo)
    SELECT 'PF Clase ' || lpad(g::text, 3, '0'),
           (SELECT min(id_entrenador) FROM public.entrenador WHERE nombre = 'PF Entrenador'),
           (ARRAY['LUNES','MARTES','MIERCOLES','JUEVES','VIERNES','SABADO','DOMINGO'])[g % 7 + 1],
           TIME '06:00' + (g % 14) * INTERVAL '1 hour', TIME '07:00' + (g % 14) * INTERVAL '1 hour',
           25, 25, true
    FROM generate_series(1, 200) g;

    INSERT INTO public.reserva_clase (id_clase, codigo_socio, fecha_reserva, estado, posicion_lista_espera)
    SELECT c.id_clase, 'PF-' || lpad(((c.k * 35 + p - 1) % n + 1)::text, 7, '0'), CURRENT_DATE - 1,
           CASE WHEN p <= 25 THEN 'CONFIRMADA' ELSE 'LISTA_ESPERA' END,
           CASE WHEN p <= 25 THEN -1 ELSE p - 25 END
    FROM (SELECT id_clase, row_number() OVER (ORDER BY id_clase) - 1 AS k FROM public.clase WHERE nombre LIKE 'PF Clase %') c
    CROSS JOIN generate_series(1, 35) p;
END
$carga$;

COMMIT;

ANALYZE public.socio, public.membresia, public.pago, public.asistencia,
        public.rutina, public.rutina_ejercicio, public.clase, public.reserva_clase;
