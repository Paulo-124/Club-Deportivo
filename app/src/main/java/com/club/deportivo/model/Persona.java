package com.club.deportivo.model;

import java.time.LocalDate;
import java.time.Period;

public class Persona {
    public long id;
    public String dni;
    public String nombre;
    public String apellidos;
    /** Fecha ISO yyyy-MM-dd. */
    public String fechaNacimiento;
    public boolean activo = true;
    public boolean esJugador;
    public boolean esDelegado;
    public Posicion posicion;
    public String foto;
    public String telefono;
    public String correo;
    public boolean consentimientoAdulto;
    public Integer numeroCamiseta;
    public String fechaRegistro;
    /** Calculado por el LEFT JOIN con usuario (no es una columna de la tabla). */
    public boolean tieneAcceso;

    public String nombreCompleto() {
        return nombre + " " + apellidos;
    }

    public int edad() {
        return Period.between(LocalDate.parse(fechaNacimiento), LocalDate.now()).getYears();
    }

    public boolean esMenor() {
        return edad() < 18;
    }
}
