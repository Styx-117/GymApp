package com.smartfit.gymApp.model;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
/** Socio del gimnasio. Se persiste con JDBC en SocioDAO (tabla socio, ver database/schema.sql). */
public class Socio implements Comparable<Socio> {
    private Long idSocio;

    @NotBlank
    private String codigoSocio;

    @NotBlank
    private String nombre;

    @NotBlank
    private String apellido;

    @NotBlank
    @Size(min = 8, max = 8)
    private String dni;
    private String telefono;

    @Email
    private String correo;
    private LocalDate fechaNacimiento;
    private String direccion;
    private LocalDateTime fechaRegistro = LocalDateTime.now();
    private Boolean activo = true;

    public Socio() {}

    public Socio(String codigoSocio, String nombre, String apellido, String dni) {
        this.codigoSocio = codigoSocio;
        this.nombre = nombre;
        this.apellido = apellido;
        this.dni = dni;
    }

    public Long getIdSocio() { return idSocio; }
    public void setIdSocio(Long idSocio) { this.idSocio = idSocio; }
    public String getCodigoSocio() { return codigoSocio; }
    public void setCodigoSocio(String codigoSocio) { this.codigoSocio = codigoSocio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
    public String getNombreCompleto() { return nombre + " " + apellido; }

    @Override
    public int compareTo(Socio otro) {
        return this.codigoSocio.compareTo(otro.codigoSocio);
    }
}
