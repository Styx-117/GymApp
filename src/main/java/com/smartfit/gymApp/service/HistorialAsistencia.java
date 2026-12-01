package com.smartfit.gymApp.service;

import com.smartfit.gymApp.model.Asistencia;
import com.smartfit.gymApp.structures.listas.ListaDoblementeEnlazada;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Historial de asistencia de un socio (RF14) sobre una lista doblemente enlazada.
 * Los registros se insertan en orden cronológico con agregarFinal (O(1) por la
 * referencia a la cola), así que el cursor permite ir hacia lo más reciente o
 * retroceder hasta la primera visita sin invertir la lista.
 */
public final class HistorialAsistencia {
    public record Resumen(int visitas, LocalDate primera, LocalDate ultima, long minutosPromedio, int enSala) {}

    private final String codigoSocio;
    private final ListaDoblementeEnlazada<Asistencia> registros = new ListaDoblementeEnlazada<>();

    public HistorialAsistencia(String codigoSocio, List<Asistencia> cronologico) {
        this.codigoSocio = Objects.requireNonNull(codigoSocio);
        for (Asistencia a : cronologico) {
            if (!codigoSocio.equals(a.getCodigoSocio()))
                throw new IllegalArgumentException("El historial solo admite asistencias del socio " + codigoSocio + ".");
            registros.agregarFinal(a);
        }
    }

    public String getCodigoSocio() { return codigoSocio; }
    public int tamanio() { return registros.tamanio(); }
    public boolean estaVacio() { return registros.estaVacia(); }

    /** Empieza en la visita más reciente; anterior() retrocede en el tiempo. */
    public ListaDoblementeEnlazada<Asistencia>.Cursor desdeMasReciente() { return registros.cursorFinal(); }

    /** Empieza en la primera visita; siguiente() avanza en el tiempo. */
    public ListaDoblementeEnlazada<Asistencia>.Cursor desdePrimera() { return registros.cursorInicio(); }

    /** Recorre la lista una vez: O(n). */
    public Resumen resumen() {
        long[] minutos = {0, 0};
        int[] enSala = {0};
        registros.recorrerAdelante(a -> {
            if (a.getHoraEntrada() != null && a.getHoraSalida() != null) {
                minutos[0] += Duration.between(a.getHoraEntrada(), a.getHoraSalida()).toMinutes();
                minutos[1]++;
            } else if (a.getHoraSalida() == null) {
                enSala[0]++;
            }
        });
        var inicio = registros.cursorInicio();
        var fin = registros.cursorFinal();
        return new Resumen(registros.tamanio(),
                inicio.actual() == null ? null : inicio.actual().getFecha(),
                fin.actual() == null ? null : fin.actual().getFecha(),
                minutos[1] == 0 ? 0 : minutos[0] / minutos[1],
                enSala[0]);
    }
}
