package com.smartfit.gymApp.model;

import java.math.BigDecimal;

//Representa un plan de membresia ofrecido por la sede (ej: mensual, trimestral, anual), con su precio y duracion.
public class Plan {

    private int idPlan;
    private String nombre;
    private String descripcion;
    private int duracionMeses;
    private BigDecimal precio;

    public Plan(int idPlan, String nombre, String descripcion, int duracionMeses, BigDecimal precio) {
        this.idPlan = idPlan;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.duracionMeses = duracionMeses;
        this.precio = precio;
    }

    public int getIdPlan() {
        return idPlan;
    }

    public void setIdPlan(int idPlan) {
        this.idPlan = idPlan;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public int getDuracionMeses() {
        return duracionMeses;
    }

    public void setDuracionMeses(int duracionMeses) {
        this.duracionMeses = duracionMeses;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    @Override
    public String toString() {
        return "Plan{" +
                "idPlan=" + idPlan +
                ", nombre='" + nombre + '\'' +
                ", duracionMeses=" + duracionMeses +
                ", precio=" + precio +
                '}';
    }
}
