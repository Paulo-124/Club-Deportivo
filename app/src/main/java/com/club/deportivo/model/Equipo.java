package com.club.deportivo.model;

public class Equipo {
    public long id;
    /** FK única a persona.dni: el delegado que representa al equipo. */
    public String dniDelegado;
    public String nombre;
    /** Ruta del logotipo guardado en el almacenamiento de la app (o null). */
    public String logotipoUrl;
    public EstadoEquipo estado = EstadoEquipo.ACTIVO;

    /** Columnas calculadas por los JOIN (no existen en la tabla). */
    public long delegadoPersonaId;
    public String delegadoNombre;
    public boolean delegadoActivo = true;
    public int totalInscripciones;
}
