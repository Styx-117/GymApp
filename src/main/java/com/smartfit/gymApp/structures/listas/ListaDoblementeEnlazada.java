package com.smartfit.gymApp.structures.listas;

import java.util.function.Consumer;
import java.util.function.Predicate;

public class ListaDoblementeEnlazada<T> {
    private NodoDoble<T> cabeza;
    private NodoDoble<T> cola;
    private int tamanio;

    public void agregarFinal(T dato) {
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (cabeza == null) { cabeza = cola = nuevo; }
        else {
            nuevo.setAnterior(cola);
            cola.setSiguiente(nuevo);
            cola = nuevo;
        }
        tamanio++;
    }

    public void agregarInicio(T dato) {
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (cabeza == null) { cabeza = cola = nuevo; }
        else {
            nuevo.setSiguiente(cabeza);
            cabeza.setAnterior(nuevo);
            cabeza = nuevo;
        }
        tamanio++;
    }

    public T buscar(Predicate<T> cond) {
        for (NodoDoble<T> a = cabeza; a != null; a = a.getSiguiente())
            if (cond.test(a.getDato())) return a.getDato();
        return null;
    }

    public boolean eliminar(Predicate<T> cond) {
        NodoDoble<T> a = cabeza;
        while (a != null) {
            if (cond.test(a.getDato())) {
                if (a.getAnterior() != null) a.getAnterior().setSiguiente(a.getSiguiente());
                else cabeza = a.getSiguiente();
                if (a.getSiguiente() != null) a.getSiguiente().setAnterior(a.getAnterior());
                else cola = a.getAnterior();
                tamanio--;
                return true;
            }
            a = a.getSiguiente();
        }
        return false;
    }

    public void recorrerAdelante(Consumer<T> accion) {
        for (NodoDoble<T> a = cabeza; a != null; a = a.getSiguiente()) accion.accept(a.getDato());
    }

    public void recorrerAtras(Consumer<T> accion) {
        for (NodoDoble<T> a = cola; a != null; a = a.getAnterior()) accion.accept(a.getDato());
    }

    public boolean estaVacia() { return cabeza == null; }
    public int tamanio()      { return tamanio; }
    public void vaciar()      { cabeza = cola = null; tamanio = 0; }

    /** Cursor que inicia en el primer elemento (el más antiguo si se insertó en orden). */
    public Cursor cursorInicio() { return new Cursor(cabeza, 1); }

    /** Cursor que inicia en el último elemento: acceso O(1) gracias a la referencia a la cola. */
    public Cursor cursorFinal() { return new Cursor(cola, tamanio); }

    /**
     * Navegación bidireccional paso a paso. Cada movimiento es O(1) porque
     * solo sigue el enlace anterior o siguiente del nodo actual.
     */
    public final class Cursor {
        private NodoDoble<T> actual;
        private int posicion;

        private Cursor(NodoDoble<T> inicio, int posicion) {
            this.actual = inicio;
            this.posicion = inicio == null ? 0 : posicion;
        }

        public T actual() { return actual == null ? null : actual.getDato(); }
        /** Posición 1..n del elemento actual; 0 si la lista está vacía. */
        public int posicion() { return posicion; }
        public boolean tieneSiguiente() { return actual != null && actual.getSiguiente() != null; }
        public boolean tieneAnterior() { return actual != null && actual.getAnterior() != null; }

        public T siguiente() {
            if (!tieneSiguiente()) throw new java.util.NoSuchElementException("No hay un elemento siguiente.");
            actual = actual.getSiguiente();
            posicion++;
            return actual.getDato();
        }

        public T anterior() {
            if (!tieneAnterior()) throw new java.util.NoSuchElementException("No hay un elemento anterior.");
            actual = actual.getAnterior();
            posicion--;
            return actual.getDato();
        }
    }
}