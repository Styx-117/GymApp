-- =====================================================================
-- GymApp - Datos de prueba
--
-- Se ejecuta en cada inicio (si gymapp.database.seed-demo-data=true),
-- pero solo inserta cuando la tabla socio está vacía, así que nunca
-- duplica ni pisa datos reales. Todas las fechas son relativas al día
-- de la carga para que el panel de inicio muestre información vigente.
--
-- Cuentas de acceso creadas (solo para desarrollo, cámbialas en producción):
--   admin      / admin123
--   recepcion  / recepcion123
--   entrenador / entrenador123
-- =====================================================================

BEGIN;

DO $seed$
BEGIN
    IF EXISTS (SELECT 1 FROM public.socio) THEN
        RETURN;
    END IF;

    -- -----------------------------------------------------------------
    -- Usuarios del personal
    -- -----------------------------------------------------------------
    INSERT INTO public.usuario (nombre_usuario, contrasena, rol, estado) VALUES
        ('admin',      'admin123',      'ADMIN',      true),
        ('recepcion',  'recepcion123',  'RECEPCION',  true),
        ('entrenador', 'entrenador123', 'ENTRENADOR', true)
    ON CONFLICT (nombre_usuario) DO NOTHING;

    -- -----------------------------------------------------------------
    -- Socios (SM-0001 ... SM-0030). Los dos últimos están dados de baja.
    -- -----------------------------------------------------------------
    INSERT INTO public.socio (id_socio, codigo_socio, nombre, apellido, dni, telefono, correo,
                              direccion, fecha_nacimiento, fecha_registro, activo)
    SELECT v.n, 'SM-' || lpad(v.n::text, 4, '0'), v.nombre, v.apellido, v.dni,
           '9' || lpad((51230000 + v.n * 7919)::text, 8, '0'),
           lower(translate(v.nombre, 'áéíóúñ', 'aeioun')) || '.' ||
               lower(translate(split_part(v.apellido, ' ', 1), 'áéíóúñ', 'aeioun')) || v.n || '@correo.pe',
           v.direccion, v.nacimiento,
           CURRENT_TIMESTAMP - (v.n * 9) * INTERVAL '1 day',
           v.n <= 28
    FROM (VALUES
        ( 1, 'Lucía',     'Quispe Mamani',      '45218763', 'Av. San Martín 512, Ica',          DATE '1994-03-12'),
        ( 2, 'Carlos',    'Huamán Torres',      '47120985', 'Calle Lima 230, Ica',              DATE '1990-07-25'),
        ( 3, 'María',     'Flores Rojas',       '46301258', 'Jr. Ayacucho 118, Ica',            DATE '1998-11-02'),
        ( 4, 'José',      'Ramírez Castillo',   '43987612', 'Av. Municipalidad 77, Ica',        DATE '1987-01-30'),
        ( 5, 'Ana',       'Gutiérrez Salazar',  '72451036', 'Urb. San Isidro B-14, Ica',        DATE '2001-05-18'),
        ( 6, 'Luis',      'Mendoza Cáceres',    '41236598', 'Calle Grau 405, Ica',              DATE '1985-09-09'),
        ( 7, 'Rosa',      'Chávez Paredes',     '70985214', 'Av. Los Maestros 980, Ica',        DATE '1999-12-21'),
        ( 8, 'Jorge',     'Vargas Medina',      '44789632', 'Jr. Callao 61, Ica',               DATE '1992-04-04'),
        ( 9, 'Carmen',    'Espinoza Ríos',      '73654120', 'Res. La Angostura C-3, Ica',       DATE '2002-08-15'),
        (10, 'Miguel',    'Sánchez Pérez',      '42563987', 'Av. Cutervo 344, Ica',             DATE '1989-02-27'),
        (11, 'Patricia',  'Rojas Aguilar',      '45632178', 'Calle Bolívar 156, Ica',           DATE '1995-06-11'),
        (12, 'Diego',     'Torres Valdivia',    '71258963', 'Urb. Santa María D-8, Ica',        DATE '2000-10-08'),
        (13, 'Sofía',     'Palomino Huarcaya',  '74125896', 'Av. Matías Manzanilla 620, Ica',   DATE '2003-01-19'),
        (14, 'Fernando',  'Cárdenas Loayza',    '40896325', 'Jr. Huánuco 212, Ica',             DATE '1983-07-07'),
        (15, 'Valeria',   'Navarro Peña',       '72369854', 'Calle Tacna 88, Ica',              DATE '2001-03-29'),
        (16, 'Ricardo',   'Ortiz Benavides',    '43658741', 'Av. Grau 1020, Ica',               DATE '1988-12-01'),
        (17, 'Gabriela',  'Cruz Montoya',       '46985231', 'Urb. Los Viñedos A-5, Ica',        DATE '1996-09-23'),
        (18, 'Andrés',    'Herrera Yupanqui',   '70321456', 'Calle Piura 340, Ica',             DATE '1999-05-05'),
        (19, 'Daniela',   'Morales Lévano',     '75896321', 'Av. Fray Ramón Rojas 15, Ica',     DATE '2004-02-14'),
        (20, 'Raúl',      'Castro Uribe',       '41987456', 'Jr. Moquegua 450, Ica',            DATE '1986-11-17'),
        (21, 'Elena',     'Saravia Pacheco',    '47851236', 'Calle Independencia 72, Ica',      DATE '1993-08-26'),
        (22, 'Pedro',     'Ccahua Arone',       '44123698', 'Av. Arenales 233, Ica',            DATE '1991-04-30'),
        (23, 'Milagros',  'Tasayco Uchuya',     '73258741', 'Urb. Divino Maestro E-2, Ica',     DATE '2002-06-03'),
        (24, 'Óscar',     'Hernández Bendezú',  '42789654', 'Calle Loreto 199, Ica',            DATE '1984-10-12'),
        (25, 'Karina',    'Mendoza Hernández',  '76321458', 'Av. Juan José Elías 410, Ica',     DATE '2004-12-09'),
        (26, 'Héctor',    'Pariona Gómez',      '45874123', 'Jr. Amazonas 57, Ica',             DATE '1994-01-22'),
        (27, 'Natalia',   'Echegaray Solís',    '71478523', 'Calle Cajamarca 304, Ica',         DATE '2000-07-16'),
        (28, 'Sebastián', 'Muñante Hernández',  '74852369', 'Urb. San Joaquín F-11, Ica',       DATE '2003-09-28'),
        (29, 'Verónica',  'Lozano Quintanilla', '43215879', 'Av. Ayabaca 140, Ica',             DATE '1987-03-08'),
        (30, 'Gustavo',   'Bendezú Ramos',      '46587412', 'Jr. Junín 286, Ica',               DATE '1992-05-24')
    ) AS v(n, nombre, apellido, dni, direccion, nacimiento);

    -- Las altas futuras deben continuar en SM-0031.
    PERFORM setval(pg_get_serial_sequence('public.socio', 'id_socio'),
                   (SELECT max(id_socio) FROM public.socio));

    -- -----------------------------------------------------------------
    -- Entrenadores (el último está inactivo)
    -- -----------------------------------------------------------------
    INSERT INTO public.entrenador (nombre, apellido, especialidad, telefono, activo) VALUES
        ('Renzo',    'Aquije Pérez',    'Spinning y cardio',        '956123478', true),
        ('Fiorella', 'Ormeño Cabrera',  'Yoga y pilates',           '987456123', true),
        ('Kevin',    'Ventura Lujan',   'Musculación y fuerza',     '945789612', true),
        ('Paola',    'Cartagena Ruiz',  'Baile y zumba',            '912365478', true),
        ('Martín',   'Hernández Siguas','Entrenamiento funcional',  '936985214', true),
        ('Lorena',   'Ávalos Matta',    'Box y HIIT',               '978452136', false);

    -- -----------------------------------------------------------------
    -- Clases de la semana (dia_semana sin tildes, como lo guarda la app)
    -- -----------------------------------------------------------------
    INSERT INTO public.clase (nombre, id_entrenador, dia_semana, hora_inicio, hora_fin, cupo_maximo, cupo_actual, activo)
    SELECT v.nombre, e.id_entrenador, v.dia, v.ini, v.fin, v.cupo, 0, v.activo
    FROM (SELECT x.*, row_number() OVER () AS orden FROM (VALUES
        ('Spinning matutino',   'Aquije Pérez',     'LUNES',     TIME '06:30', TIME '07:30',  5, true),
        ('Yoga Vinyasa',        'Ormeño Cabrera',   'LUNES',     TIME '19:00', TIME '20:00', 15, true),
        ('Body Pump',           'Ventura Lujan',    'MARTES',    TIME '18:00', TIME '19:00', 20, true),
        ('Zumba',               'Cartagena Ruiz',   'MARTES',    TIME '20:00', TIME '21:00', 25, true),
        ('Funcional',           'Hernández Siguas', 'MIERCOLES', TIME '07:00', TIME '08:00', 12, true),
        ('Pilates',             'Ormeño Cabrera',   'JUEVES',    TIME '09:00', TIME '10:00',  4, true),
        ('Spinning nocturno',   'Aquije Pérez',     'JUEVES',    TIME '19:30', TIME '20:30', 18, true),
        ('Cross training',      'Hernández Siguas', 'VIERNES',   TIME '18:30', TIME '19:30', 15, true),
        ('Zumba familiar',      'Cartagena Ruiz',   'SABADO',    TIME '10:00', TIME '11:00', 30, true),
        ('Stretching',          'Ormeño Cabrera',   'DOMINGO',   TIME '09:00', TIME '10:00', 10, false)
    ) AS x(nombre, entrenador, dia, ini, fin, cupo, activo)) AS v
    JOIN public.entrenador e ON e.apellido = v.entrenador
    ORDER BY v.orden;

    -- -----------------------------------------------------------------
    -- Reservas: confirmadas por orden de llegada y lista de espera
    -- donde la clase se llena (Spinning matutino y Pilates).
    -- -----------------------------------------------------------------
    INSERT INTO public.reserva_clase (id_clase, codigo_socio, fecha_reserva, estado, posicion_lista_espera)
    SELECT c.id_clase, 'SM-' || lpad(v.socio::text, 4, '0'), CURRENT_DATE - v.dias, v.estado, v.pos
    FROM (VALUES
        ('Spinning matutino',  1, 6, 'CONFIRMADA',   -1),
        ('Spinning matutino',  2, 6, 'CONFIRMADA',   -1),
        ('Spinning matutino',  3, 5, 'CONFIRMADA',   -1),
        ('Spinning matutino',  4, 5, 'CONFIRMADA',   -1),
        ('Spinning matutino',  5, 4, 'CONFIRMADA',   -1),
        ('Spinning matutino',  6, 3, 'LISTA_ESPERA',  1),
        ('Spinning matutino',  7, 2, 'LISTA_ESPERA',  2),
        ('Spinning matutino',  8, 1, 'LISTA_ESPERA',  3),
        ('Spinning matutino',  9, 7, 'CANCELADA',    -1),
        ('Yoga Vinyasa',      10, 4, 'CONFIRMADA',   -1),
        ('Yoga Vinyasa',      11, 3, 'CONFIRMADA',   -1),
        ('Yoga Vinyasa',      13, 2, 'CONFIRMADA',   -1),
        ('Body Pump',         12, 3, 'CONFIRMADA',   -1),
        ('Body Pump',         14, 3, 'CONFIRMADA',   -1),
        ('Body Pump',         16, 2, 'CONFIRMADA',   -1),
        ('Body Pump',         18, 1, 'CONFIRMADA',   -1),
        ('Zumba',             15, 2, 'CONFIRMADA',   -1),
        ('Zumba',             17, 2, 'CONFIRMADA',   -1),
        ('Zumba',             19, 1, 'CONFIRMADA',   -1),
        ('Funcional',         20, 4, 'CONFIRMADA',   -1),
        ('Funcional',         22, 2, 'CONFIRMADA',   -1),
        ('Pilates',           21, 5, 'CONFIRMADA',   -1),
        ('Pilates',           23, 4, 'CONFIRMADA',   -1),
        ('Pilates',           25, 3, 'CONFIRMADA',   -1),
        ('Pilates',           27, 3, 'CONFIRMADA',   -1),
        ('Pilates',           24, 2, 'LISTA_ESPERA',  1),
        ('Pilates',           26, 1, 'LISTA_ESPERA',  2),
        ('Spinning nocturno',  1, 2, 'CONFIRMADA',   -1),
        ('Spinning nocturno', 28, 1, 'CONFIRMADA',   -1),
        ('Cross training',     3, 1, 'CONFIRMADA',   -1),
        ('Cross training',    12, 1, 'CONFIRMADA',   -1),
        ('Zumba familiar',     5, 0, 'CONFIRMADA',   -1)
    ) AS v(clase, socio, dias, estado, pos)
    JOIN public.clase c ON c.nombre = v.clase;

    UPDATE public.clase c
    SET cupo_actual = (SELECT count(*) FROM public.reserva_clase r
                       WHERE r.id_clase = c.id_clase AND r.estado = 'CONFIRMADA');

    -- -----------------------------------------------------------------
    -- Equipos (EQ-0001 ... EQ-0012) e incidencias
    -- -----------------------------------------------------------------
    INSERT INTO public.equipo (codigo_equipo, nombre, tipo, ubicacion, fecha_adquisicion, estado) VALUES
        ('EQ-0001', 'Caminadora Life Fitness T5',    'Cardio',     'Zona cardio',      DATE '2022-02-10', 'OPERATIVO'),
        ('EQ-0002', 'Caminadora Life Fitness T5',    'Cardio',     'Zona cardio',      DATE '2022-02-10', 'EN_MANTENIMIENTO'),
        ('EQ-0003', 'Elíptica Precor EFX 835',       'Cardio',     'Zona cardio',      DATE '2021-08-15', 'OPERATIVO'),
        ('EQ-0004', 'Bicicleta de spinning Keiser',  'Cardio',     'Sala de ciclismo', DATE '2023-01-20', 'OPERATIVO'),
        ('EQ-0005', 'Bicicleta de spinning Keiser',  'Cardio',     'Sala de ciclismo', DATE '2023-01-20', 'FUERA_DE_SERVICIO'),
        ('EQ-0006', 'Prensa de piernas 45°',         'Fuerza',     'Zona de máquinas', DATE '2020-11-05', 'OPERATIVO'),
        ('EQ-0007', 'Máquina Smith',                 'Fuerza',     'Zona de máquinas', DATE '2021-03-18', 'OPERATIVO'),
        ('EQ-0008', 'Polea alta / jalón',            'Fuerza',     'Zona de máquinas', DATE '2021-03-18', 'OPERATIVO'),
        ('EQ-0009', 'Banco plano regulable',         'Peso libre', 'Zona de pesas',    DATE '2022-06-30', 'OPERATIVO'),
        ('EQ-0010', 'Rack de mancuernas 2-30 kg',    'Peso libre', 'Zona de pesas',    DATE '2020-09-12', 'OPERATIVO'),
        ('EQ-0011', 'Remo Concept2',                 'Cardio',     'Zona funcional',   DATE '2023-07-04', 'OPERATIVO'),
        ('EQ-0012', 'Equipo de sonido sala grupal',  'Accesorio',  'Sala de clases',   DATE '2019-05-22', 'EN_MANTENIMIENTO');

    INSERT INTO public.incidencia (codigo_equipo, descripcion, prioridad, fecha_reporte, fecha_atencion, estado) VALUES
        ('EQ-0005', 'La resistencia magnética no responde',            1, CURRENT_DATE - 3,  NULL,              'PENDIENTE'),
        ('EQ-0002', 'Banda de la caminadora patina al aumentar la velocidad', 1, CURRENT_DATE - 2, NULL,      'PENDIENTE'),
        ('EQ-0012', 'Un parlante se escucha distorsionado',            2, CURRENT_DATE - 4,  NULL,              'PENDIENTE'),
        ('EQ-0008', 'Cable de la polea con desgaste visible',          2, CURRENT_DATE - 1,  NULL,              'PENDIENTE'),
        ('EQ-0009', 'Tapiz del banco rasgado en el respaldo',          3, CURRENT_DATE,      NULL,              'PENDIENTE'),
        ('EQ-0001', 'Pantalla de la consola sin brillo',               2, CURRENT_DATE - 20, CURRENT_DATE - 18, 'ATENDIDA'),
        ('EQ-0006', 'Ruido al bajar el carro de la prensa',            3, CURRENT_DATE - 15, CURRENT_DATE - 12, 'ATENDIDA'),
        ('EQ-0004', 'Pedal derecho flojo',                             1, CURRENT_DATE - 9,  CURRENT_DATE - 9,  'ATENDIDA');

    -- -----------------------------------------------------------------
    -- Planes, membresías y pagos (módulo de trabajo futuro)
    -- -----------------------------------------------------------------
    INSERT INTO public.plan (nombre, descripcion, duracion_meses, precio) VALUES
        ('Smart Mensual',     'Acceso a la sede, zona de pesas y cardio',            1,   99.90),
        ('Black Mensual',     'Acceso a todas las sedes y clases grupales',          1,  129.90),
        ('Black Trimestral',  'Plan Black con descuento por pago trimestral',        3,  349.90),
        ('Black Anual',       'Plan Black con el mayor descuento por pago anual',   12, 1199.00);

    -- estado guarda solo ACTIVA/CANCELADA; la vigencia se deduce de las fechas.
    INSERT INTO public.membresia (codigo_socio, id_plan, fecha_inicio, fecha_fin, estado)
    SELECT s.codigo_socio, p.id_plan, x.inicio,
           (x.inicio + make_interval(months => p.duracion_meses))::date - 1,
           'ACTIVA'
    FROM public.socio s
    CROSS JOIN LATERAL (SELECT (s.id_socio - 1) % 4 + 1 AS plan_n,
                               CURRENT_DATE - ((s.id_socio * 7) % 35)::int AS inicio) x
    JOIN public.plan p ON p.id_plan = x.plan_n
    WHERE s.activo;

    -- Los socios dados de baja conservan una membresía ya vencida.
    INSERT INTO public.membresia (codigo_socio, id_plan, fecha_inicio, fecha_fin, estado)
    SELECT s.codigo_socio, 1, CURRENT_DATE - 75, CURRENT_DATE - 46, 'ACTIVA'
    FROM public.socio s
    WHERE NOT s.activo;

    -- SM-0027 sigue activo pero su membresía venció hace 3 días: no puede registrar entrada.
    UPDATE public.membresia
    SET id_plan = 1, fecha_inicio = CURRENT_DATE - 33, fecha_fin = CURRENT_DATE - 3
    WHERE codigo_socio = 'SM-0027';

    -- Una membresía cancelada para mostrar que se conserva en el historial.
    INSERT INTO public.membresia (codigo_socio, id_plan, fecha_inicio, fecha_fin, estado)
    VALUES ('SM-0030', 2, CURRENT_DATE - 40, CURRENT_DATE - 11, 'CANCELADA');

    INSERT INTO public.pago (id_membresia, monto, fecha_pago, metodo_pago)
    SELECT m.id_membresia, p.precio, m.fecha_inicio,
           (ARRAY['TARJETA','EFECTIVO','TRANSFERENCIA'])[m.id_membresia % 3 + 1]
    FROM public.membresia m
    JOIN public.plan p ON p.id_plan = m.id_plan;

    -- -----------------------------------------------------------------
    -- Asistencias de la última semana (y algunas entradas abiertas hoy)
    -- -----------------------------------------------------------------
    INSERT INTO public.asistencia (codigo_socio, fecha, hora_entrada, hora_salida)
    SELECT s.codigo_socio, CURRENT_DATE - d.dia,
           TIME '06:00' + ((s.id_socio * 37 + d.dia * 53) % 840) * INTERVAL '1 minute',
           TIME '06:00' + ((s.id_socio * 37 + d.dia * 53) % 840 + 75) * INTERVAL '1 minute'
    FROM public.socio s
    CROSS JOIN generate_series(1, 7) AS d(dia)
    WHERE s.activo AND (s.id_socio + d.dia) % 3 <> 0;

    INSERT INTO public.asistencia (codigo_socio, fecha, hora_entrada, hora_salida)
    SELECT s.codigo_socio, CURRENT_DATE, TIME '07:00' + s.id_socio * INTERVAL '4 minute',
           CASE WHEN s.id_socio % 2 = 0 THEN TIME '08:15' + s.id_socio * INTERVAL '4 minute' END
    FROM public.socio s
    WHERE s.activo AND s.id_socio <= 8;

    -- -----------------------------------------------------------------
    -- Ejercicios y rutinas (módulo de trabajo futuro)
    -- -----------------------------------------------------------------
    INSERT INTO public.ejercicio (nombre, series, repeticiones, descanso_segundos, grupo_muscular) VALUES
        ('Sentadilla con barra',     4, 10,  90, 'Piernas'),
        ('Prensa de piernas',        4, 12,  90, 'Piernas'),
        ('Peso muerto rumano',       3, 10,  90, 'Piernas'),
        ('Press de banca',           4,  8, 120, 'Pecho'),
        ('Aperturas con mancuernas', 3, 12,  60, 'Pecho'),
        ('Jalón al pecho',           4, 10,  90, 'Espalda'),
        ('Remo con barra',           4, 10,  90, 'Espalda'),
        ('Press militar',            3, 10,  90, 'Hombros'),
        ('Curl de bíceps',           3, 12,  60, 'Brazos'),
        ('Plancha abdominal',        3, 1,   45, 'Core');

    INSERT INTO public.rutina (codigo_socio, nombre, fecha_asignacion, id_entrenador)
    SELECT 'SM-' || lpad(v.socio::text, 4, '0'), v.nombre, CURRENT_DATE - v.dias, e.id_entrenador
    FROM (VALUES
        (1, 'Fuerza tren inferior',  10, 'Ventura Lujan'),
        (2, 'Full body principiante', 7, 'Hernández Siguas'),
        (4, 'Hipertrofia torso',      5, 'Ventura Lujan'),
        (7, 'Tonificación general',   3, 'Hernández Siguas'),
        (12, 'Fuerza tren superior',  1, 'Ventura Lujan')
    ) AS v(socio, nombre, dias, entrenador)
    JOIN public.entrenador e ON e.apellido = v.entrenador
    ORDER BY v.socio;

    INSERT INTO public.rutina_ejercicio (id_rutina, id_ejercicio, orden)
    SELECT r.id_rutina, e.id_ejercicio, v.orden
    FROM (VALUES
        ('Fuerza tren inferior',   'Sentadilla con barra',     1),
        ('Fuerza tren inferior',   'Prensa de piernas',        2),
        ('Fuerza tren inferior',   'Peso muerto rumano',       3),
        ('Fuerza tren inferior',   'Plancha abdominal',        4),
        ('Full body principiante', 'Prensa de piernas',        1),
        ('Full body principiante', 'Jalón al pecho',           2),
        ('Full body principiante', 'Press de banca',           3),
        ('Full body principiante', 'Plancha abdominal',        4),
        ('Hipertrofia torso',      'Press de banca',           1),
        ('Hipertrofia torso',      'Aperturas con mancuernas', 2),
        ('Hipertrofia torso',      'Remo con barra',           3),
        ('Hipertrofia torso',      'Press militar',            4),
        ('Tonificación general',   'Sentadilla con barra',     1),
        ('Tonificación general',   'Jalón al pecho',           2),
        ('Tonificación general',   'Curl de bíceps',           3),
        ('Fuerza tren superior',   'Press de banca',           1),
        ('Fuerza tren superior',   'Remo con barra',           2),
        ('Fuerza tren superior',   'Press militar',            3),
        ('Fuerza tren superior',   'Curl de bíceps',           4)
    ) AS v(rutina, ejercicio, orden)
    JOIN public.rutina r ON r.nombre = v.rutina
    JOIN public.ejercicio e ON e.nombre = v.ejercicio;

    -- -----------------------------------------------------------------
    -- Historial de auditoría inicial
    -- -----------------------------------------------------------------
    INSERT INTO public.auditoria (id_usuario, accion, fecha_hora, detalle, activo)
    SELECT u.id_usuario, v.accion, CURRENT_TIMESTAMP - v.horas * INTERVAL '1 hour', v.detalle, true
    FROM (VALUES
        ('admin',     'CARGA_INICIAL',        48, 'Carga de datos de prueba'),
        ('recepcion', 'REGISTRAR_SOCIO',      30, 'SM-0028 Sebastián Muñante Hernández'),
        ('recepcion', 'RESERVAR_CLASE',       20, 'SM-0008 en Spinning matutino (lista de espera)'),
        ('admin',     'REGISTRAR_INCIDENCIA', 10, 'EQ-0005 prioridad 1'),
        ('recepcion', 'BAJA_SOCIO',            2, 'SM-0030 Gustavo Bendezú Ramos')
    ) AS v(usuario, accion, horas, detalle)
    JOIN public.usuario u ON u.nombre_usuario = v.usuario;
END
$seed$;

COMMIT;
