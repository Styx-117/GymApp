-- Ejecutar una vez en bases creadas antes de la migración.
-- No elimina ni corrige filas huérfanas: PostgreSQL detendrá la migración para conservar los datos.

BEGIN;

CREATE TABLE IF NOT EXISTS public.rutina_ejercicio (
    id_rutina integer NOT NULL,
    id_ejercicio integer NOT NULL,
    orden integer NOT NULL,
    CONSTRAINT rutina_ejercicio_pkey PRIMARY KEY (id_rutina,id_ejercicio),
    CONSTRAINT rutina_ejercicio_orden_key UNIQUE (id_rutina,orden),
    CONSTRAINT rutina_ejercicio_orden_check CHECK (orden > 0),
    CONSTRAINT rutina_ejercicio_id_rutina_fkey FOREIGN KEY (id_rutina) REFERENCES public.rutina(id_rutina) ON DELETE CASCADE,
    CONSTRAINT rutina_ejercicio_id_ejercicio_fkey FOREIGN KEY (id_ejercicio) REFERENCES public.ejercicio(id_ejercicio)
);

ALTER TABLE public.asistencia ALTER COLUMN fecha SET NOT NULL;
ALTER TABLE public.asistencia ALTER COLUMN hora_entrada SET NOT NULL;
ALTER TABLE public.membresia ALTER COLUMN id_plan SET NOT NULL;
ALTER TABLE public.membresia ALTER COLUMN estado SET NOT NULL;
ALTER TABLE public.pago ALTER COLUMN id_membresia SET NOT NULL;
ALTER TABLE public.pago ALTER COLUMN fecha_pago SET NOT NULL;
ALTER TABLE public.rutina ALTER COLUMN nombre SET NOT NULL;
ALTER TABLE public.rutina ALTER COLUMN fecha_asignacion SET NOT NULL;
ALTER TABLE public.ejercicio ALTER COLUMN series SET NOT NULL;
ALTER TABLE public.ejercicio ALTER COLUMN repeticiones SET NOT NULL;
ALTER TABLE public.ejercicio ALTER COLUMN descanso_segundos SET NOT NULL;
ALTER TABLE public.ejercicio ALTER COLUMN grupo_muscular SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='asistencia_codigo_socio_fkey' AND conrelid='public.asistencia'::regclass) THEN
        ALTER TABLE public.asistencia ADD CONSTRAINT asistencia_codigo_socio_fkey FOREIGN KEY (codigo_socio) REFERENCES public.socio(codigo_socio);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='membresia_codigo_socio_fkey' AND conrelid='public.membresia'::regclass) THEN
        ALTER TABLE public.membresia ADD CONSTRAINT membresia_codigo_socio_fkey FOREIGN KEY (codigo_socio) REFERENCES public.socio(codigo_socio);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='reserva_clase_codigo_socio_fkey' AND conrelid='public.reserva_clase'::regclass) THEN
        ALTER TABLE public.reserva_clase ADD CONSTRAINT reserva_clase_codigo_socio_fkey FOREIGN KEY (codigo_socio) REFERENCES public.socio(codigo_socio);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='rutina_codigo_socio_fkey' AND conrelid='public.rutina'::regclass) THEN
        ALTER TABLE public.rutina ADD CONSTRAINT rutina_codigo_socio_fkey FOREIGN KEY (codigo_socio) REFERENCES public.socio(codigo_socio);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='asistencia_horas_check' AND conrelid='public.asistencia'::regclass) THEN
        ALTER TABLE public.asistencia ADD CONSTRAINT asistencia_horas_check CHECK (hora_salida IS NULL OR (hora_entrada IS NOT NULL AND hora_salida >= hora_entrada));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='membresia_fechas_check' AND conrelid='public.membresia'::regclass) THEN
        ALTER TABLE public.membresia ADD CONSTRAINT membresia_fechas_check CHECK (fecha_fin >= fecha_inicio);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='membresia_estado_check' AND conrelid='public.membresia'::regclass) THEN
        ALTER TABLE public.membresia ADD CONSTRAINT membresia_estado_check CHECK (estado IN ('ACTIVA','VENCIDA','POR_VENCER','CANCELADA'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='plan_duracion_precio_check' AND conrelid='public.plan'::regclass) THEN
        ALTER TABLE public.plan ADD CONSTRAINT plan_duracion_precio_check CHECK (duracion_meses > 0 AND precio >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ejercicio_datos_check' AND conrelid='public.ejercicio'::regclass) THEN
        ALTER TABLE public.ejercicio ADD CONSTRAINT ejercicio_datos_check CHECK (series > 0 AND repeticiones > 0 AND descanso_segundos >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='pago_datos_check' AND conrelid='public.pago'::regclass) THEN
        ALTER TABLE public.pago ADD CONSTRAINT pago_datos_check CHECK (monto >= 0 AND (metodo_pago IS NULL OR metodo_pago IN ('EFECTIVO','TARJETA','TRANSFERENCIA')));
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS asistencia_fecha_id_idx ON public.asistencia(fecha DESC,id_asistencia DESC);
CREATE INDEX IF NOT EXISTS asistencia_socio_fecha_idx ON public.asistencia(codigo_socio,fecha DESC);
CREATE UNIQUE INDEX IF NOT EXISTS asistencia_entrada_abierta_socio_idx ON public.asistencia(codigo_socio) WHERE hora_salida IS NULL;
CREATE INDEX IF NOT EXISTS membresia_socio_inicio_idx ON public.membresia(codigo_socio,fecha_inicio DESC);
CREATE INDEX IF NOT EXISTS membresia_fecha_fin_idx ON public.membresia(fecha_fin) WHERE estado <> 'CANCELADA';
CREATE INDEX IF NOT EXISTS rutina_socio_fecha_idx ON public.rutina(codigo_socio,fecha_asignacion DESC);
CREATE INDEX IF NOT EXISTS rutina_entrenador_idx ON public.rutina(id_entrenador) WHERE id_entrenador IS NOT NULL;
COMMIT;
