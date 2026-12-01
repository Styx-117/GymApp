package com.smartfit.gymApp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Component
public class DatabaseBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DatabaseBootstrap.class);

    private final DataSource dataSource;
    private final boolean seedDemoData;
    private final boolean reset;

    public DatabaseBootstrap(
            DataSource dataSource,
            @Value("${gymapp.database.seed-demo-data:true}") boolean seedDemoData,
            @Value("${gymapp.database.reset:false}") boolean reset) {
        this.dataSource = dataSource;
        this.seedDemoData = seedDemoData;
        this.reset = reset;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            if (reset) {
                log.warn("gymapp.database.reset=true: se borrara TODO el esquema public y se volvera a crear.");
            }
            for (String scriptPath : scripts(reset, seedDemoData)) {
                String script = new ClassPathResource(scriptPath).getContentAsString(StandardCharsets.UTF_8);
                for (String sql : splitStatements(script)) {
                    statement.execute(sql);
                }
                log.info("Script aplicado: {}", scriptPath);
            }
        } catch (IOException | SQLException exception) {
            throw new IllegalStateException("No se pudo completar la inicializacion de la base de datos.", exception);
        }
    }

    static List<String> scripts(boolean reset, boolean seedDemoData) {
        List<String> scripts = new ArrayList<>();
        if (reset) scripts.add("database/reset.sql");
        scripts.add("database/schema.sql");
        if (seedDemoData) scripts.add("database/seed.sql");
        return scripts;
    }

    public static List<String> splitStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        String dollarQuote = null;
        boolean singleQuote = false;
        boolean doubleQuote = false;
        boolean lineComment = false;
        boolean blockComment = false;

        for (int i = 0; i < script.length(); i++) {
            char character = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : '\0';

            if (lineComment) {
                current.append(character);
                if (character == '\n') {
                    lineComment = false;
                }
                continue;
            }
            if (blockComment) {
                current.append(character);
                if (character == '*' && next == '/') {
                    current.append(next);
                    i++;
                    blockComment = false;
                }
                continue;
            }
            if (dollarQuote != null) {
                if (script.startsWith(dollarQuote, i)) {
                    current.append(dollarQuote);
                    i += dollarQuote.length() - 1;
                    dollarQuote = null;
                } else {
                    current.append(character);
                }
                continue;
            }
            if (singleQuote) {
                current.append(character);
                if (character == '\'' && next == '\'') {
                    current.append(next);
                    i++;
                } else if (character == '\'') {
                    singleQuote = false;
                }
                continue;
            }
            if (doubleQuote) {
                current.append(character);
                if (character == '"' && next == '"') {
                    current.append(next);
                    i++;
                } else if (character == '"') {
                    doubleQuote = false;
                }
                continue;
            }
            if (character == '-' && next == '-') {
                current.append(character).append(next);
                i++;
                lineComment = true;
            } else if (character == '/' && next == '*') {
                current.append(character).append(next);
                i++;
                blockComment = true;
            } else if (character == '\'') {
                current.append(character);
                singleQuote = true;
            } else if (character == '"') {
                current.append(character);
                doubleQuote = true;
            } else if (character == '$') {
                String delimiter = dollarQuoteAt(script, i);
                if (delimiter == null) {
                    current.append(character);
                } else {
                    current.append(delimiter);
                    i += delimiter.length() - 1;
                    dollarQuote = delimiter;
                }
            } else if (character == ';') {
                addStatement(statements, current);
            } else {
                current.append(character);
            }
        }

        addStatement(statements, current);
        return statements;
    }

    private static String dollarQuoteAt(String script, int start) {
        int end = script.indexOf('$', start + 1);
        if (end < 0) {
            return null;
        }
        String tag = script.substring(start + 1, end);
        if (!tag.isEmpty() && !tag.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            return null;
        }
        return script.substring(start, end + 1);
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String sql = current.toString().trim();
        if (!sql.isEmpty()) {
            statements.add(sql);
        }
        current.setLength(0);
    }
}
