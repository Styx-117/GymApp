-- Borra todos los datos de rendimiento (prefijo PF-). No toca otros datos.
BEGIN;
DELETE FROM public.auditoria WHERE detalle LIKE 'PF-%' OR detalle LIKE '%· PF-%';
DELETE FROM public.socio WHERE codigo_socio LIKE 'PF-%';  -- cascada: membresías, pagos, asistencias, rutinas, reservas
DELETE FROM public.clase WHERE nombre LIKE 'PF Clase %';
DELETE FROM public.rutina_ejercicio WHERE id_ejercicio IN (SELECT id_ejercicio FROM public.ejercicio WHERE nombre LIKE 'PF Ejercicio %');
DELETE FROM public.ejercicio WHERE nombre LIKE 'PF Ejercicio %';
DELETE FROM public.entrenador WHERE nombre = 'PF Entrenador'
  AND NOT EXISTS (SELECT 1 FROM public.clase c WHERE c.id_entrenador = entrenador.id_entrenador)
  AND NOT EXISTS (SELECT 1 FROM public.rutina r WHERE r.id_entrenador = entrenador.id_entrenador);
DELETE FROM public.plan WHERE nombre LIKE 'PF %'
  AND NOT EXISTS (SELECT 1 FROM public.membresia m WHERE m.id_plan = plan.id_plan);
COMMIT;
VACUUM ANALYZE public.socio, public.membresia, public.asistencia, public.rutina, public.rutina_ejercicio, public.reserva_clase;
