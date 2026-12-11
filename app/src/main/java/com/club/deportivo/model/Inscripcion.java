package com.club.deportivo.model;

public class Inscripcion {
    public long idCampeonato;
    public long idEquipo;
    public String fechaInscripcion;
    public long registradoPor;

    /** Columnas calculadas por los JOIN. */
    public String campeonatoTitulo;
    public EstadoCampeonato campeonatoEstado;
    public String equipoNombre;
    public String registradoPorEmail;
}
