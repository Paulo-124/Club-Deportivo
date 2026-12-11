package com.club.deportivo.model;

public class Usuario {
    public long id;
    public String email;
    public String passwordHash;
    public String passwordSalt;
    public Rol rol;
    public boolean activo = true;
    public boolean debeCambiarClave;
    /** null = cuenta técnica (sin persona vinculada). */
    public Long personaId;
    public String fechaRegistro;
    public String ultimoIngreso;
    /** Columnas calculadas por el LEFT JOIN con persona. */
    public String personaNombre;
    public boolean personaActiva = true;
}
