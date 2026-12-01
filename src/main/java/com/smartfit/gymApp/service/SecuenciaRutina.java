package com.smartfit.gymApp.service;

import com.smartfit.gymApp.model.Ejercicio;
import com.smartfit.gymApp.structures.listas.ListaEnlazadaSimple;
import java.util.List;

/**
 * Secuencia ordenada de ejercicios de una rutina (RF16) sobre una lista enlazada
 * simple. El orden de la lista es el orden en que se guardan (rutina_ejercicio.orden).
 */
public final class SecuenciaRutina {
    private final ListaEnlazadaSimple<Ejercicio> ejercicios = new ListaEnlazadaSimple<>();

    public SecuenciaRutina() {}

    public SecuenciaRutina(List<Ejercicio> ordenados) {
        for (Ejercicio e : ordenados) agregar(e);
    }

    /** Agrega al final de la secuencia; un ejercicio no puede repetirse en la misma rutina. */
    public void agregar(Ejercicio ejercicio) {
        if (ejercicio == null) throw new IllegalArgumentException("Selecciona un ejercicio.");
        if (contiene(ejercicio.getIdEjercicio()))
            throw new IllegalArgumentException("El ejercicio ya está en la rutina.");
        ejercicios.agregarFinal(ejercicio);
    }

    public Ejercicio quitar(int indice) { return ejercicios.eliminarEn(indice); }

    /** Sube un puesto; devuelve la nueva posición. */
    public int subir(int indice) {
        if (indice <= 0) return indice;
        ejercicios.mover(indice, indice - 1);
        return indice - 1;
    }

    /** Baja un puesto; devuelve la nueva posición. */
    public int bajar(int indice) {
        if (indice >= ejercicios.tamanio() - 1) return indice;
        ejercicios.mover(indice, indice + 1);
        return indice + 1;
    }

    public boolean contiene(int idEjercicio) {
        return ejercicios.buscar(e -> e.getIdEjercicio() == idEjercicio) != null;
    }

    public Ejercicio obtener(int indice) { return ejercicios.obtener(indice); }
    public int tamanio() { return ejercicios.tamanio(); }
    public boolean estaVacia() { return ejercicios.estaVacia(); }
    public void vaciar() { ejercicios.vaciar(); }

    /** Ejercicios en el orden de la rutina. */
    public List<Ejercicio> ejercicios() { return ejercicios.aLista(); }

    /** Identificadores en orden, tal como se guardan en rutina_ejercicio. */
    public List<Integer> ids() { return ejercicios().stream().map(Ejercicio::getIdEjercicio).toList(); }
}
