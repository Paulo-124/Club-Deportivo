package com.club.deportivo.model;

public enum Rol {
    ADMIN, DELEGADO, JUGADOR;

    public static Rol desde(String texto) {
        return texto == null ? null : valueOf(texto);
    }
}
