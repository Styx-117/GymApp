package com.smartfit.gymApp.service;

import com.smartfit.gymApp.model.Asistencia;
import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.structures.listas.ListaDoblementeEnlazada;
import com.smartfit.gymApp.structures.listas.ListaEnlazadaSimple;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.NoSuchElementException;
import static org.junit.jupiter.api.Assertions.*;

class HistorialYSecuenciaTest {
    private static Asistencia visita(int id, int dia, String entrada, String salida) {
        return new Asistencia(id, "SM-0001", LocalDate.of(2026, 11, dia), LocalTime.parse(entrada),
                salida == null ? null : LocalTime.parse(salida));
    }

    private static Ejercicio ej(int id) { return new Ejercicio(id, "E" + id, 3, 10, 60, "Core"); }

    @Test void cursorRecorreLaListaDobleEnAmbosSentidos() {
        ListaDoblementeEnlazada<String> lista = new ListaDoblementeEnlazada<>();
        assertNull(lista.cursorInicio().actual());
        assertEquals(0, lista.cursorFinal().posicion());
        lista.agregarFinal("a"); lista.agregarFinal("b"); lista.agregarFinal("c");
        var c = lista.cursorFinal();
        assertEquals("c", c.actual()); assertEquals(3, c.posicion());
        assertFalse(c.tieneSiguiente());
        assertEquals("b", c.anterior()); assertEquals("a", c.anterior());
        assertEquals(1, c.posicion()); assertFalse(c.tieneAnterior());
        assertThrows(NoSuchElementException.class, c::anterior);
        assertEquals("b", c.siguiente());
    }

    @Test void listaSimpleInsertaEliminaYMuevePorPosicion() {
        ListaEnlazadaSimple<String> lista = new ListaEnlazadaSimple<>();
        lista.agregarFinal("a"); lista.agregarFinal("b"); lista.agregarFinal("c");
        lista.insertarEn(1, "x");
        assertEquals(List.of("a", "x", "b", "c"), lista.aLista());
        assertEquals("x", lista.eliminarEn(1));
        lista.mover(2, 0);
        assertEquals(List.of("c", "a", "b"), lista.aLista());
        assertEquals("a", lista.obtener(1));
        assertEquals(3, lista.tamanio());
        assertThrows(IndexOutOfBoundsException.class, () -> lista.obtener(3));
        assertThrows(IndexOutOfBoundsException.class, () -> lista.insertarEn(5, "z"));
    }

    @Test void historialEmpiezaEnLaVisitaMasRecienteYResume() {
        HistorialAsistencia h = new HistorialAsistencia("SM-0001", List.of(
                visita(1, 10, "07:00", "08:00"), visita(2, 12, "18:00", "19:30"), visita(3, 14, "07:15", null)));
        var c = h.desdeMasReciente();
        assertEquals(3, c.actual().getIdAsistencia());
        assertEquals(2, c.anterior().getIdAsistencia());
        assertEquals(1, h.desdePrimera().actual().getIdAsistencia());
        HistorialAsistencia.Resumen r = h.resumen();
        assertEquals(3, r.visitas());
        assertEquals(LocalDate.of(2026, 11, 10), r.primera());
        assertEquals(LocalDate.of(2026, 11, 14), r.ultima());
        assertEquals(75, r.minutosPromedio());
        assertEquals(1, r.enSala());
    }

    @Test void historialRechazaRegistrosDeOtroSocio() {
        Asistencia ajena = new Asistencia(9, "SM-0002", LocalDate.now(), LocalTime.NOON, null);
        assertThrows(IllegalArgumentException.class, () -> new HistorialAsistencia("SM-0001", List.of(ajena)));
    }

    @Test void secuenciaConservaOrdenEvitaDuplicadosYReordena() {
        SecuenciaRutina s = new SecuenciaRutina(List.of(ej(5), ej(2), ej(9)));
        assertEquals(List.of(5, 2, 9), s.ids());
        assertThrows(IllegalArgumentException.class, () -> s.agregar(ej(2)));
        assertEquals(0, s.subir(1));
        assertEquals(List.of(2, 5, 9), s.ids());
        assertEquals(2, s.bajar(2));
        assertEquals(2, s.bajar(1));
        assertEquals(List.of(2, 9, 5), s.ids());
        assertEquals(9, s.quitar(1).getIdEjercicio());
        s.agregar(ej(7));
        assertEquals(List.of(2, 5, 7), s.ids());
    }
}
