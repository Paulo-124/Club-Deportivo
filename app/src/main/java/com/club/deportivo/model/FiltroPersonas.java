package com.club.deportivo.model;

/** Lo que el usuario eligió en la pantalla de la lista de personas. */
public class FiltroPersonas {
    public enum Tipo { TODOS, JUGADORES, DELEGADOS }

    public String texto = "";
    public Tipo tipo = Tipo.TODOS;
    public boolean activos = true;
    public boolean inactivos = false;
    public Posicion posicion;

    public FiltroPersonas copia() {
        FiltroPersonas f = new FiltroPersonas();
        f.texto = texto;
        f.tipo = tipo;
        f.activos = activos;
        f.inactivos = inactivos;
        f.posicion = posicion;
        return f;
    }
}
