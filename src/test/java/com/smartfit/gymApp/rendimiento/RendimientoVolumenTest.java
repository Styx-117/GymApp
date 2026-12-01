package com.smartfit.gymApp.rendimiento;

import com.smartfit.gymApp.config.ConexionBD;
import com.smartfit.gymApp.config.DatabaseBootstrap;
import com.smartfit.gymApp.model.Socio;
import com.smartfit.gymApp.repository.SocioDAO;
import com.smartfit.gymApp.service.*;
import com.smartfit.gymApp.structures.arboles.ABB;
import com.smartfit.gymApp.structures.avl.ArbolAVL;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de rendimiento con volumen (no se ejecuta en "mvnw test").
 *
 * Ejecutar SOLO contra una base de pruebas:
 *   mvnw test -Dtest=RendimientoVolumenTest -Drendimiento=true [-Drendimiento.socios=50000] [-Drendimiento.conservar=true]
 *
 * Carga database/performance/carga_volumen.sql (prefijo PF-), mide las operaciones reales
 * de los servicios (JDBC + estructuras) y deja un informe en target/rendimiento/informe.md.
 * Al terminar ejecuta limpieza.sql, salvo que se pida conservar los datos.
 */
@EnabledIfSystemProperty(named = "rendimiento", matches = "true")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RendimientoVolumenTest {
    private static final int CALENTAMIENTO = 3, REPETICIONES = 20;
    private static final StringBuilder informe = new StringBuilder();
    private static final List<String[]> filas = new ArrayList<>();
    private static int socios;

    @BeforeAll static void cargarVolumen() throws Exception {
        int pedido = Integer.getInteger("rendimiento.socios", 50_000);
        try (Connection c = ConexionBD.conectar(); Statement st = c.createStatement()) {
            boolean hay;
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM socio WHERE codigo_socio LIKE 'PF-%'")) { rs.next(); hay = rs.getLong(1) > 0; }
            if (!hay) {
                long t = System.nanoTime();
                st.execute("SET gymapp.perf_socios = '" + pedido + "'");
                ejecutarScript(st, "database/performance/carga_volumen.sql");
                informe.append("Carga de volumen: ").append(ms(System.nanoTime() - t)).append(" ms\n\n");
            }
            try (ResultSet rs = st.executeQuery("SELECT (SELECT count(*) FROM socio),(SELECT count(*) FROM asistencia),"
                    + "(SELECT count(*) FROM membresia),(SELECT count(*) FROM rutina),(SELECT count(*) FROM rutina_ejercicio),"
                    + "(SELECT count(*) FROM pago),(SELECT count(*) FROM reserva_clase),version()")) {
                rs.next();
                socios = (int) rs.getLong(1);
                informe.append("| Tabla | Filas |\n|---|---:|\n");
                String[] t = {"socio", "asistencia", "membresia", "rutina", "rutina_ejercicio", "pago", "reserva_clase"};
                for (int i = 0; i < t.length; i++) informe.append("| ").append(t[i]).append(" | ").append(String.format("%,d", rs.getLong(i + 1))).append(" |\n");
                informe.append("\nServidor: ").append(rs.getString(8).split(",")[0]).append("  \nJava: ").append(System.getProperty("java.version"))
                        .append(" · ").append(Runtime.getRuntime().availableProcessors()).append(" CPU\n\n");
            }
        }
    }

    @AfterAll static void escribirInforme() throws Exception {
        StringBuilder md = new StringBuilder("# Informe de rendimiento GymApp\n\n").append(informe)
                .append("## Operaciones (").append(REPETICIONES).append(" repeticiones, tras ").append(CALENTAMIENTO).append(" de calentamiento)\n\n")
                .append("| Operación | p50 (ms) | p95 (ms) | máx (ms) | Detalle |\n|---|---:|---:|---:|---|\n");
        for (String[] f : filas) md.append("| ").append(String.join(" | ", f)).append(" |\n");
        Path salida = Paths.get("target", "rendimiento", "informe.md");
        Files.createDirectories(salida.getParent());
        Files.writeString(salida, md);
        System.out.println("\n" + md + "\nInforme: " + salida.toAbsolutePath());
        if (!Boolean.getBoolean("rendimiento.conservar")) {
            try (Connection c = ConexionBD.conectar(); Statement st = c.createStatement()) {
                ejecutarScript(st, "database/performance/limpieza.sql");
            }
        }
    }

    // ------------------------------------------------------------------ BD + servicios

    @Test @Order(1) void socios() {
        SocioService s = new SocioService();
        medir("Socios · página 1 (pantalla Socios)", () -> s.buscarPagina("", null, 0, 50).total());
        medir("Socios · buscar \"quispe\"", () -> s.buscarPagina("quispe", null, 0, 50).total());
        medir("Socios · buscar código exacto (AVL)", () -> s.buscarPagina("pf-0025000", null, 0, 50).total());
        medir("Socios · página 500 (OFFSET alto)", () -> s.buscarPagina("", null, 499, 50).total());
    }

    @Test @Order(2) void asistencia() throws Exception {
        AsistenciaService a = new AsistenciaService();
        medir("Asistencia · página 1 (90 días)", () -> a.buscarPagina("", 0, 50).total());
        medir("Asistencia · buscar socio \"pf-00250\"", () -> a.buscarPagina("pf-00250", 0, 50).total());
        medir("Asistencia · historial RF14 (lista doble)", () -> (long) a.historial("PF-0025000").tamanio());
        List<String> vigentes = new ArrayList<>();
        try (Connection c = ConexionBD.conectar(); PreparedStatement ps = c.prepareStatement(
                "SELECT s.codigo_socio FROM socio s WHERE s.codigo_socio LIKE 'PF-%' AND s.activo AND EXISTS (SELECT 1 FROM membresia m "
                + "WHERE m.codigo_socio=s.codigo_socio AND m.estado='ACTIVA' AND (now() AT TIME ZONE 'America/Lima')::date BETWEEN m.fecha_inicio AND m.fecha_fin) "
                + "AND NOT EXISTS (SELECT 1 FROM asistencia x WHERE x.codigo_socio=s.codigo_socio AND x.hora_salida IS NULL) LIMIT 40")) {
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) vigentes.add(rs.getString(1)); }
        }
        Iterator<String> it = vigentes.iterator();
        medir("Asistencia · registrar entrada (validaciones + auditoría)", () -> a.registrarEntrada(it.next()) ? 1L : 0L);
    }

    @Test @Order(3) void membresiasRutinasPanel() throws Exception {
        MembresiaService m = new MembresiaService();
        medir("Membresías · página 1", () -> m.buscarPagina("", 0, 50).total());
        medir("Membresías · RF08 \"por_vencer\"", () -> m.buscarPagina("por_vencer", 0, 50).total());
        RutinaService r = new RutinaService();
        medir("Rutinas · página 1 con ejercicios", () -> r.buscarPagina("", 0, 50).total());
        DashboardService d = new DashboardService();
        medir("Panel de inicio (14 indicadores)", () -> { try { return d.cargar().cifras()[0]; } catch (SQLException e) { throw new RuntimeException(e); } });
        int clase;
        try (Connection c = ConexionBD.conectar(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT min(id_clase) FROM clase WHERE nombre LIKE 'PF Clase %'")) { rs.next(); clase = rs.getInt(1); }
        ReservaService rs = ReservaService.getInstance();
        medir("Reservas · cargar clase + cola FIFO y espera", () -> (long) rs.cargarClase(clase).filas().size());
    }

    // ------------------------------------------------------------------ estructuras con volumen real

    @Test @Order(4) void estructurasConSociosReales() {
        List<Socio> todos = new SocioDAO().listarSocios();
        assertEquals(socios, todos.size());
        long t = System.nanoTime();
        ArbolAVL<Socio> avl = new ArbolAVL<>();
        for (Socio s : todos) avl.insertar(s);
        long construir = System.nanoTime() - t;
        int n = todos.size(), altura = avl.altura();
        double limite = 1.4405 * (Math.log(n + 2) / Math.log(2)) - 0.3277;
        assertTrue(altura <= limite, "La altura del AVL supera la cota teórica");

        Random azar = new Random(7);
        long comparacionesAvl = 0;
        t = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            Socio clave = todos.get(azar.nextInt(n));
            assertSame(clave, avl.buscar(clave));
            comparacionesAvl += avl.getComparaciones();
        }
        long buscar = System.nanoTime() - t;
        long comparacionesLineal = 0;
        azar = new Random(7);
        for (int i = 0; i < 10_000; i++) {
            Socio clave = todos.get(azar.nextInt(n));
            for (Socio s : todos) { comparacionesLineal++; if (s.compareTo(clave) == 0) break; }
        }
        informe.append("## Estructuras con ").append(String.format("%,d", n)).append(" socios reales\n\n")
                .append("| Medida | AVL | Búsqueda lineal |\n|---|---:|---:|\n")
                .append("| Construcción | ").append(ms(construir)).append(" ms · ").append(avl.getTotalRotaciones()).append(" rotaciones | — |\n")
                .append("| Altura | ").append(altura).append(" (cota 1.44·log₂n = ").append(String.format("%.1f", limite)).append(") | ").append(n).append(" |\n")
                .append("| Comparaciones promedio por búsqueda | ").append(String.format("%.1f", comparacionesAvl / 10_000.0))
                .append(" | ").append(String.format("%,.0f", comparacionesLineal / 10_000.0)).append(" |\n")
                .append("| 10 000 búsquedas | ").append(ms(buscar)).append(" ms | — |\n")
                .append("| Bitácora del AVL | ").append(String.format("%,d", avl.getBitacora().length())).append(" caracteres | — |\n\n");

        // ABB con claves ya ordenadas (como llegan de la BD): se degenera en lista.
        int muestra = Math.min(n, 3_000);
        ABB<Socio> abb = new ABB<>();
        for (int i = 0; i < muestra; i++) abb.insertar(todos.get(i));
        abb.buscar(todos.get(muestra - 1));
        ArbolAVL<Socio> avlMuestra = new ArbolAVL<>();
        for (int i = 0; i < muestra; i++) avlMuestra.insertar(todos.get(i));
        avlMuestra.buscar(todos.get(muestra - 1));
        informe.append("ABB vs AVL con ").append(String.format("%,d", muestra)).append(" claves ordenadas: comparaciones para hallar la última = ")
                .append(abb.getComparaciones()).append(" (ABB degenerado) vs ").append(avlMuestra.getComparaciones()).append(" (AVL).\n\n");
    }

    // ------------------------------------------------------------------ utilidades

    private static void medir(String nombre, Supplier<Long> op) {
        long detalle = 0;
        for (int i = 0; i < CALENTAMIENTO; i++) detalle = op.get();
        long[] t = new long[REPETICIONES];
        for (int i = 0; i < REPETICIONES; i++) { long a = System.nanoTime(); detalle = op.get(); t[i] = System.nanoTime() - a; }
        Arrays.sort(t);
        filas.add(new String[]{nombre, ms(t[t.length / 2]), ms(t[(int) Math.ceil(t.length * 0.95) - 1]), ms(t[t.length - 1]),
                String.format("%,d", detalle)});
    }

    private static String ms(long nanos) { return String.format(Locale.ROOT, "%.1f", nanos / 1e6); }

    private static void ejecutarScript(Statement st, String ruta) throws Exception {
        st.execute("SET statement_timeout = 0"); // la carga masiva supera el límite de 15 s del pool
        for (String sql : DatabaseBootstrap.splitStatements(Files.readString(Paths.get(ruta)))) {
            if (sql.startsWith("VACUUM")) { st.getConnection().setAutoCommit(true); }
            st.execute(sql);
        }
        st.execute("RESET statement_timeout");
    }
}
