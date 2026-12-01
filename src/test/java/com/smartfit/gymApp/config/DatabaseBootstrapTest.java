package com.smartfit.gymApp.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseBootstrapTest {
    @Test
    void separaSentenciasSinDividirBloquesPostgresNiLiterales() {
        String script = """
                CREATE TABLE demo (nombre text);
                DO $block$
                BEGIN
                    PERFORM 'valor; con separador';
                    PERFORM "columna; literal";
                END
                $block$;
                INSERT INTO demo VALUES ('otro; valor');
                """;

        List<String> statements = DatabaseBootstrap.splitStatements(script);

        assertEquals(3, statements.size());
        assertEquals("CREATE TABLE demo (nombre text)", statements.get(0));
        assertTrue(statements.get(1).startsWith("DO $block$"));
        assertEquals("INSERT INTO demo VALUES ('otro; valor')", statements.get(2));
    }

    @Test
    void ignoraSeparadoresDentroDeComentarios() {
        String script = """
                -- comentario; que no termina la sentencia
                SELECT 1; /* comentario; interno */ SELECT 2;
                """;

        assertEquals(2, DatabaseBootstrap.splitStatements(script).size());
    }

    @Test
    void scriptsEmpaquetadosSeDividenEnSentenciasCompletas() throws IOException {
        String schema = new ClassPathResource("database/schema.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        String seed = new ClassPathResource("database/seed.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        List<String> schemaStatements = DatabaseBootstrap.splitStatements(schema);
        List<String> seedStatements = DatabaseBootstrap.splitStatements(seed);

        assertEquals(16, schemaStatements.stream()
                .filter(statement -> statement.contains("CREATE TABLE IF NOT EXISTS"))
                .count());
        assertTrue(schemaStatements.stream().noneMatch(statement -> statement.contains("<<<<<<<")));
        assertEquals(3, seedStatements.size());
        assertTrue(seedStatements.get(1).startsWith("DO $seed$"));
    }

    @Test
    void elReinicioSoloSeEjecutaCuandoSeSolicita() {
        assertEquals(List.of("database/schema.sql", "database/seed.sql"), DatabaseBootstrap.scripts(false, true));
        assertEquals(List.of("database/schema.sql"), DatabaseBootstrap.scripts(false, false));
        assertEquals(List.of("database/reset.sql", "database/schema.sql", "database/seed.sql"),
                DatabaseBootstrap.scripts(true, true));
    }
}
