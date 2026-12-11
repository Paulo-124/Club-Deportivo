package com.club.deportivo.util;

import android.content.Context;
import android.content.SharedPreferences;
import com.club.deportivo.model.Rol;
import com.club.deportivo.model.Usuario;

/** Guarda quién ingresó (id, correo, rol, persona) para que la sesión sobreviva al cierre de la app. */
public class SessionManager {
    private static final String ARCHIVO = "sesion";
    private static final String K_ID = "usuario_id";
    private static final String K_EMAIL = "email";
    private static final String K_ROL = "rol";
    private static final String K_PERSONA = "persona_id";
    private static final String K_DEBE_CAMBIAR = "debe_cambiar";

    private final SharedPreferences prefs;

    public SessionManager(Context contexto) {
        prefs = contexto.getApplicationContext().getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public void iniciar(Usuario u) {
        prefs.edit()
                .putLong(K_ID, u.id)
                .putString(K_EMAIL, u.email)
                .putString(K_ROL, u.rol.name())
                .putLong(K_PERSONA, u.personaId == null ? 0L : u.personaId)
                .putBoolean(K_DEBE_CAMBIAR, u.debeCambiarClave)
                .apply();
    }

    public void cerrar() {
        prefs.edit().clear().apply();
    }

    public void marcarClaveCambiada() {
        prefs.edit().putBoolean(K_DEBE_CAMBIAR, false).apply();
    }

    public boolean estaActiva() { return prefs.getLong(K_ID, 0L) != 0L; }
    public boolean debeCambiarClave() { return estaActiva() && prefs.getBoolean(K_DEBE_CAMBIAR, false); }
    public long getUsuarioId() { return prefs.getLong(K_ID, 0L); }
    public long getPersonaId() { return prefs.getLong(K_PERSONA, 0L); }
    public String getEmail() { return prefs.getString(K_EMAIL, ""); }
    public Rol getRol() { return estaActiva() ? Rol.desde(prefs.getString(K_ROL, null)) : null; }

    public boolean esAdmin() { return getRol() == Rol.ADMIN; }
    public boolean esDelegado() { return getRol() == Rol.DELEGADO; }
    public boolean esJugador() { return getRol() == Rol.JUGADOR; }
}
