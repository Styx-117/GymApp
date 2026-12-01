-- =====================================================================
-- GymApp - REINICIO COMPLETO DE LA BASE DE DATOS
--
-- ¡DESTRUCTIVO! Borra TODAS las tablas, datos, secuencias e índices del
-- esquema public y deja el esquema vacío. Después, schema.sql vuelve a
-- crear la estructura y seed.sql carga los datos de prueba.
--
-- Formas de ejecutarlo:
--   1) Desde la aplicación (no necesita psql):
--        mvnw spring-boot:run -Dspring-boot.run.arguments=--gymapp.database.reset=true
--   2) Manualmente:
--        psql "$PG_CONNECTION_URI" -v ON_ERROR_STOP=1 -f database/reset.sql \
--             -f database/schema.sql -f database/seed.sql
-- =====================================================================

DROP SCHEMA IF EXISTS public CASCADE;
CREATE SCHEMA public;
GRANT ALL ON SCHEMA public TO CURRENT_USER;
GRANT USAGE ON SCHEMA public TO PUBLIC;
