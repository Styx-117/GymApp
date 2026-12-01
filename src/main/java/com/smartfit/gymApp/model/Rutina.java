package com.smartfit.gymApp.model;

import java.time.LocalDate;

/** Representa una rutina asignada y su entrenador responsable. */
public class Rutina {

    private int idRutina;
    private String codigoSocio;
    private String nombre;
    private LocalDate fechaAsignacion;
    private Integer idEntrenador;

    public Rutina(int idRutina, String codigoSocio, String nombre,
                   LocalDate fechaAsignacion, Integer idEntrenador) {
        this.idRutina = idRutina;
        this.codigoSocio = codigoSocio;
        this.nombre = nombre;
        this.fechaAsignacion = fechaAsignacion;
        this.idEntrenador = idEntrenador;
    }

    public int getIdRutina() {
        return idRutina;
    }

    public void setIdRutina(int idRutina) {
        this.idRutina = idRutina;
    }

    public String getCodigoSocio() {
        return codigoSocio;
    }

    public void setCodigoSocio(String codigoSocio) {
        this.codigoSocio = codigoSocio;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDate getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDate fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public Integer getIdEntrenador() {
        return idEntrenador;
    }

    public void setIdEntrenador(Integer idEntrenador) {
        this.idEntrenador = idEntrenador;
    }

    @Override
    public String toString() {
        return "Rutina{" +
                "idRutina=" + idRutina +
                ", codigoSocio='" + codigoSocio + '\'' +
                ", nombre='" + nombre + '\'' +
                ", fechaAsignacion=" + fechaAsignacion +
                '}';
    }
}
