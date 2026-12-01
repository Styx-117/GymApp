BEGIN;

DO $seed$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM public.socio) THEN
        INSERT INTO public.plan (nombre, descripcion, duracion_meses, precio)
        SELECT v.nombre, 'Plan de demostracion generado automaticamente', v.meses, v.precio
        FROM (VALUES
            ('DEMO-PLAN-01', 1, 39.90),
            ('DEMO-PLAN-02', 3, 99.90),
            ('DEMO-PLAN-03', 6, 179.90),
            ('DEMO-PLAN-04', 12, 299.90),
            ('DEMO-PLAN-05', 24, 499.90)
        ) AS v(nombre, meses, precio)
        WHERE NOT EXISTS (
            SELECT 1 FROM public.plan p WHERE p.nombre = v.nombre
        );

        INSERT INTO public.entrenador (nombre, apellido, especialidad, activo)
        SELECT 'Demo entrenador ' || n, 'Datos de prueba', 'Acondicionamiento', true
        FROM generate_series(1, 20) AS g(n)
        WHERE NOT EXISTS (
            SELECT 1 FROM public.entrenador e
            WHERE e.nombre = 'Demo entrenador ' || n
        );

        INSERT INTO public.ejercicio (nombre, series, repeticiones, descanso_segundos, grupo_muscular)
        SELECT 'DEMO-EJ-' || lpad(n::text, 2, '0'), 3, 12, 60,
               CASE (n - 1) % 5
                   WHEN 0 THEN 'Piernas'
                   WHEN 1 THEN 'Espalda'
                   WHEN 2 THEN 'Pecho'
                   WHEN 3 THEN 'Brazos'
                   ELSE 'Core'
               END
        FROM generate_series(1, 20) AS g(n)
        WHERE NOT EXISTS (
            SELECT 1 FROM public.ejercicio e
            WHERE e.nombre = 'DEMO-EJ-' || lpad(n::text, 2, '0')
        );

        INSERT INTO public.clase (nombre, dia_semana, hora_inicio, hora_fin, cupo_maximo, cupo_actual, activo)
        SELECT 'DEMO-Clase-' || n, 'Lunes', TIME '18:00', TIME '19:00', 20, 0, true
        FROM generate_series(1, 5) AS g(n)
        WHERE NOT EXISTS (
            SELECT 1 FROM public.clase c WHERE c.nombre = 'DEMO-Clase-' || n
        );

        INSERT INTO public.socio (
            codigo_socio, nombre, apellido, dni, fecha_registro, activo
        )
        SELECT 'DEMO-' || lpad(n::text, 8, '0'),
               'Socio de demostracion',
               'Registro ' || lpad(n::text, 5, '0'),
               (10000000 + n)::text,
               CURRENT_TIMESTAMP - (n % 365) * INTERVAL '1 day',
               true
        FROM generate_series(1, 10000) AS g(n);

        WITH socios_demo AS (
            SELECT s.codigo_socio,
                   substring(s.codigo_socio FROM '([0-9]+)$')::integer AS numero
            FROM public.socio s
            WHERE s.codigo_socio LIKE 'DEMO-%'
        ),
        membresias_demo AS (
            SELECT s.codigo_socio,
                   p.id_plan,
                   p.precio,
                   CURRENT_DATE - (s.numero % 365) AS fecha_inicio,
                   ((CURRENT_DATE - (s.numero % 365))
                       + make_interval(months => p.duracion_meses))::date - 1 AS fecha_fin
            FROM socios_demo s
            JOIN public.plan p
              ON p.nombre = 'DEMO-PLAN-' || lpad((((s.numero - 1) % 5) + 1)::text, 2, '0')
        )
        INSERT INTO public.membresia (
            codigo_socio, id_plan, fecha_inicio, fecha_fin, estado
        )
        SELECT codigo_socio, id_plan, fecha_inicio, fecha_fin,
               CASE
                   WHEN fecha_fin < CURRENT_DATE THEN 'VENCIDA'
                   WHEN fecha_fin <= CURRENT_DATE + 10 THEN 'POR_VENCER'
                   ELSE 'ACTIVA'
               END
        FROM membresias_demo;

        INSERT INTO public.pago (id_membresia, monto, fecha_pago, metodo_pago)
        SELECT m.id_membresia, p.precio, CURRENT_DATE, 'TARJETA'
        FROM public.membresia m
        JOIN public.plan p ON p.id_plan = m.id_plan
        WHERE m.codigo_socio LIKE 'DEMO-%';

        INSERT INTO public.asistencia (codigo_socio, fecha, hora_entrada, hora_salida)
        SELECT s.codigo_socio,
               CURRENT_DATE - d.dia,
               TIME '07:00' + ((s.numero + d.dia * 17) % 600) * INTERVAL '1 minute',
               TIME '07:45' + ((s.numero + d.dia * 17) % 600) * INTERVAL '1 minute'
        FROM (
            SELECT codigo_socio,
                   substring(codigo_socio FROM '([0-9]+)$')::integer AS numero
            FROM public.socio
            WHERE codigo_socio LIKE 'DEMO-%'
        ) s
        CROSS JOIN generate_series(1, 10) AS d(dia);

        WITH socios_demo AS (
            SELECT s.codigo_socio,
                   substring(s.codigo_socio FROM '([0-9]+)$')::integer AS numero
            FROM public.socio s
            WHERE s.codigo_socio LIKE 'DEMO-%'
        ),
        entrenadores_demo AS (
            SELECT e.id_entrenador,
                   row_number() OVER (ORDER BY e.nombre)::integer AS numero
            FROM public.entrenador e
            WHERE e.nombre LIKE 'Demo entrenador %'
        )
        INSERT INTO public.rutina (codigo_socio, nombre, fecha_asignacion, id_entrenador)
        SELECT s.codigo_socio, 'Rutina de demostracion',
               CURRENT_DATE - (s.numero % 180),
               e.id_entrenador
        FROM socios_demo s
        JOIN entrenadores_demo e ON e.numero = ((s.numero - 1) % 20) + 1;

        INSERT INTO public.rutina_ejercicio (id_rutina, id_ejercicio, orden)
        SELECT r.id_rutina, e.id_ejercicio, orden.numero
        FROM public.rutina r
        CROSS JOIN generate_series(1, 5) AS orden(numero)
        JOIN public.ejercicio e
          ON e.nombre = 'DEMO-EJ-' || lpad(orden.numero::text, 2, '0')
        WHERE r.nombre = 'Rutina de demostracion'
          AND r.codigo_socio LIKE 'DEMO-%';
    END IF;
END
$seed$;

COMMIT;
