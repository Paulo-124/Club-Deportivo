package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import com.club.deportivo.data.DbContract.UsuarioT;
import com.club.deportivo.model.ResultadoAuth;
import com.club.deportivo.model.Rol;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.util.PasswordUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Consultas y cambios sobre la tabla usuario (Guías 2 y 4). */
public class UsuarioDao {

    /** Guía 2, paso 2. LEFT JOIN y no INNER: el administrador no tiene persona y desaparecería del resultado. */
    static final String SELECT_BASE =
            "SELECT u.*, (p.nombre || ' ' || p.apellidos) AS persona_nombre, p.activo AS persona_activa " +
            "FROM usuario u LEFT JOIN persona p ON p.id = u.persona_id ";

    /** Sal de relleno: se calcula un hash aunque el correo no exista, para que el tiempo de respuesta no delate qué correos existen. */
    private static final String SAL_FALSA = "AAAAAAAAAAAAAAAAAAAAAA==";

    private final DbHelper helper;

    public UsuarioDao(Context contexto) {
        this.helper = DbHelper.getInstance(contexto);
    }

    // ---------------------------------------------------------------- lectura

    public Usuario obtener(long id) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.id = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    public Usuario obtenerPorPersonaId(long personaId) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.persona_id = ?", new String[]{String.valueOf(personaId)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /** Guía 2, paso 4. COLLATE NOCASE: ADMIN@club.pe y admin@club.pe son el mismo correo. */
    public Usuario obtenerPorEmail(String email) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.email = ? COLLATE NOCASE",
                new String[]{normalizar(email)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /** Guía 4, paso 2. */
    public List<Usuario> listar() {
        String sql = SELECT_BASE + "ORDER BY u.rol, u.email COLLATE NOCASE";
        return leerLista(helper.getReadableDatabase().rawQuery(sql, null));
    }

    /** Guía 4, paso 3. excluirId = 0 en un usuario nuevo. */
    public boolean existeEmail(String email, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM usuario WHERE email = ? COLLATE NOCASE AND id <> ? LIMIT 1",
                new String[]{normalizar(email), String.valueOf(excluirId)})) {
            return c.moveToFirst();
        }
    }

    // ---------------------------------------------------------- autenticación

    /**
     * Guía 2, paso 5. El mensaje es el mismo si el correo no existe o si la contraseña es incorrecta:
     * así nadie puede averiguar qué correos están registrados probando en el login.
     */
    public ResultadoAuth autenticar(String email, String clave) {
        Usuario u = obtenerPorEmail(email);
        if (u == null) {
            PasswordUtils.hash(clave, SAL_FALSA);
            return ResultadoAuth.credencialesIncorrectas();
        }
        if (!PasswordUtils.verificar(clave, u.passwordSalt, u.passwordHash)) {
            return ResultadoAuth.credencialesIncorrectas();
        }
        if (!u.activo || !u.personaActiva) {
            return ResultadoAuth.cuentaInactiva();
        }
        registrarIngreso(u.id);
        return ResultadoAuth.ok(u);
    }

    /** Guía 2, paso 6. */
    public boolean cambiarClave(long usuarioId, String claveActual, String claveNueva) {
        Usuario u = obtener(usuarioId);
        if (u == null || !PasswordUtils.verificar(claveActual, u.passwordSalt, u.passwordHash)) {
            return false;
        }
        guardarClave(usuarioId, claveNueva, false);
        return true;
    }

    /** Genera una sal nueva, calcula el hash y fija si deberá cambiarla en su próximo ingreso. */
    void guardarClave(long usuarioId, String clave, boolean debeCambiar) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = new ContentValues();
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(clave, salt));
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, debeCambiar ? 1 : 0);
        helper.getWritableDatabase().update(UsuarioT.TABLA, v,
                UsuarioT.ID + " = ?", new String[]{String.valueOf(usuarioId)});
    }

    /** Ejercicio G2-2. */
    private void registrarIngreso(long usuarioId) {
        helper.getWritableDatabase().execSQL(
                "UPDATE usuario SET ultimo_ingreso = datetime('now','localtime') WHERE id = ?",
                new Object[]{usuarioId});
    }

    // -------------------------------------------------------------- escritura

    /**
     * Guía 4, paso 4. Todo usuario nuevo recibe DEBE_CAMBIAR_CLAVE = 1:
     * la contraseña que eligió el administrador deja de servir en cuanto el usuario ingresa por primera vez.
     */
    public long insertar(Usuario u, String claveInicial) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = aValores(u);
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(claveInicial, salt));
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, 1);
        return helper.getWritableDatabase().insertOrThrow(UsuarioT.TABLA, null, v);
    }

    /** Guía 4, paso 5. nuevaClave = null: la contraseña actual no cambia. */
    public void actualizar(Usuario u, String nuevaClave) {
        helper.getWritableDatabase().update(UsuarioT.TABLA, aValores(u),
                UsuarioT.ID + " = ?", new String[]{String.valueOf(u.id)});
        if (nuevaClave != null) {
            guardarClave(u.id, nuevaClave, true);   // true: deberá cambiarla en su próximo ingreso
        }
    }

    // ----------------------------------------------------------------- mapeo

    static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Valores comunes a insertar y actualizar (no incluye contraseña). */
    static ContentValues aValores(Usuario u) {
        ContentValues v = new ContentValues();
        v.put(UsuarioT.EMAIL, normalizar(u.email));
        v.put(UsuarioT.ROL, u.rol.name());
        v.put(UsuarioT.ACTIVO, u.activo ? 1 : 0);
        if (u.personaId == null) v.putNull(UsuarioT.PERSONA_ID); else v.put(UsuarioT.PERSONA_ID, u.personaId);
        return v;
    }

    /** Guía 2, paso 3. Los índices se piden UNA vez, antes del while; el cursor siempre se cierra. */
    static List<Usuario> leerLista(Cursor c) {
        List<Usuario> lista = new ArrayList<>();
        try {
            int iId = c.getColumnIndexOrThrow(UsuarioT.ID);
            int iEmail = c.getColumnIndexOrThrow(UsuarioT.EMAIL);
            int iHash = c.getColumnIndexOrThrow(UsuarioT.PASSWORD_HASH);
            int iSalt = c.getColumnIndexOrThrow(UsuarioT.PASSWORD_SALT);
            int iRol = c.getColumnIndexOrThrow(UsuarioT.ROL);
            int iActivo = c.getColumnIndexOrThrow(UsuarioT.ACTIVO);
            int iDebe = c.getColumnIndexOrThrow(UsuarioT.DEBE_CAMBIAR_CLAVE);
            int iPersona = c.getColumnIndexOrThrow(UsuarioT.PERSONA_ID);
            int iReg = c.getColumnIndexOrThrow(UsuarioT.FECHA_REGISTRO);
            int iUltimo = c.getColumnIndexOrThrow(UsuarioT.ULTIMO_INGRESO);
            int iPNombre = c.getColumnIndexOrThrow("persona_nombre");
            int iPActiva = c.getColumnIndexOrThrow("persona_activa");
            while (c.moveToNext()) {
                Usuario u = new Usuario();
                u.id = c.getLong(iId);
                u.email = c.getString(iEmail);
                u.passwordHash = c.getString(iHash);
                u.passwordSalt = c.getString(iSalt);
                u.rol = Rol.valueOf(c.getString(iRol));
                u.activo = c.getInt(iActivo) == 1;
                u.debeCambiarClave = c.getInt(iDebe) == 1;
                u.personaId = c.isNull(iPersona) ? null : c.getLong(iPersona);
                u.fechaRegistro = c.getString(iReg);
                u.ultimoIngreso = c.getString(iUltimo);
                u.personaNombre = c.getString(iPNombre);                     // null en cuentas técnicas
                u.personaActiva = c.isNull(iPActiva) || c.getInt(iPActiva) == 1;
                lista.add(u);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
