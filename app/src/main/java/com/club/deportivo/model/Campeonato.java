package com.club.deportivo.model;

public class Campeonato {
    public long id;
    public String denominacion;
    public String temporada;
    public int anio;
    /** Fechas ISO yyyy-MM-dd. */
    public String fechaInicio;
    public String fechaFin;
    public int puntosVictoria = 3;
    public int puntosEmpate = 1;
    public EstadoCampeonato estado = EstadoCampeonato.PROGRAMADO;

    /** Calculado: equipos inscritos. */
    public int totalEquipos;

    public String titulo() {
        return denominacion + " " + temporada;
    }
}
