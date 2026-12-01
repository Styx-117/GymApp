package com.smartfit.gymApp.service;

import com.smartfit.gymApp.model.Socio;
import com.smartfit.gymApp.repository.SocioDAO;
import com.smartfit.gymApp.structures.avl.ArbolAVL;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CacheYBitacoraTest {
    static class SociosContados extends SocioDAO {
        final List<Socio> filas = new ArrayList<>();
        int lecturas;
        SociosContados() { agregar(1, "SM-0001", "Ana"); agregar(2, "SM-0002", "Luis"); }
        void agregar(long id, String codigo, String nombre) {
            Socio s = new Socio(codigo, nombre, "Prueba", String.valueOf(10000000 + id));
            s.setIdSocio(id); s.setActivo(true); filas.add(s);
        }
        @Override public List<Socio> listarSocios() { lecturas++; return List.copyOf(filas); }
        @Override public boolean registrarCliente(String n, String a, String d, String t, String c) { agregar(3, "SM-0003", n); return true; }
    }

    @Test void elDirectorioSeReutilizaEntrePaginasYSeRefrescaTrasEscribir() {
        var dao = new SociosContados();
        var servicio = new SocioService(dao, null);
        SocioService.invalidarDirectorio();
        assertEquals(2, servicio.buscarPagina("", null, 0, 50).total());
        servicio.buscarPagina("ana", null, 0, 50);
        servicio.buscarPagina("", true, 0, 1);
        assertEquals(1, dao.lecturas, "páginas y búsquedas deben reutilizar la instantánea");

        assertTrue(servicio.registrarDatos("Rosa", "Prueba", "10000003", "", ""));
        assertEquals(3, servicio.buscarPagina("", null, 0, 50).total());
        assertEquals(2, dao.lecturas, "una escritura invalida la instantánea");
    }

    @Test void codigoExactoSeResuelveConElIndice() {
        var dao = new SociosContados();
        var servicio = new SocioService(dao, null);
        SocioService.invalidarDirectorio();
        var r = servicio.buscarPagina("sm-0002", null, 0, 50);
        assertEquals(1, r.total());
        assertEquals("SM-0002", r.items().get(0).codigo());
        assertEquals(2, servicio.buscarPagina("sm-000", null, 0, 50).total(), "un código parcial busca por texto");
    }

    @Test void laBitacoraDelAvlNoCreceSinLimite() {
        ArbolAVL<Integer> avl = new ArbolAVL<>();
        for (int i = 0; i < 50_000; i++) avl.insertar(i);
        assertEquals(50_000, avl.tamanio());
        String bitacora = avl.getBitacora();
        assertTrue(bitacora.length() <= 32_768, "bitácora de " + bitacora.length() + " caracteres");
        assertTrue(bitacora.contains("Insertado 49999"), "conserva los eventos más recientes");
        assertFalse(bitacora.startsWith("Insertado 0\n"), "descarta los más antiguos");
    }
}
