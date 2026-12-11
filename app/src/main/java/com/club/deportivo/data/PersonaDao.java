package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.data.DbContract.UsuarioT;
import com.club.deportivo.model.FiltroPersonas;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.model.ResumenInicio;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Consultas y cambios sobre la tabla persona (Guías 3 y 4). */
public class PersonaDao {

    /** Todas las columnas de persona + tiene_acceso, calculado con LEFT JOIN a usuario. Termina en espacio. */
    static final String SELECT_BASE =
            "SELECT p.*, (u.id IS NOT NULL) AS tiene_acceso " +
            "FROM persona p LEFT JOIN usuario u ON u.persona_id = p.id ";

    static final String ORDEN = " ORDER BY p.apellidos COLLATE NOCASE, p.nombre COLLATE NOCASE";

    private final DbHelper helper;

    public PersonaDao(Context contexto) {
        this.helper = DbHelper.getInstance(contexto);
    }

    // ---------------------------------------------------------------- lectura

    public Persona obtener(long id) {
        List<Persona> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE p.id = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /** Guía 3, paso 2: el WHERE se arma por partes según los filtros elegidos. */
    public List<Persona> listar(FiltroPersonas f) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        List<String> args = new ArrayList<>();

        if (f.texto != null && !f.texto.trim().isEmpty()) {
            String patron = "%" + f.texto.trim() + "%";
            where.append(" AND (p.nombre LIKE ? OR p.apellidos LIKE ? OR p.dni LIKE ?" +
                    " OR (p.nombre || ' ' || p.apellidos) LIKE ?)");
            for (int i = 0; i < 4; i++) args.add(patron);       // un valor por cada ?
        }
        if (f.tipo == FiltroPersonas.Tipo.JUGADORES) {
            where.append(" AND p.es_jugador = 1");
        } else if (f.tipo == FiltroPersonas.Tipo.DELEGADOS) {
            where.append(" AND p.es_delegado = 1");
        }
        if (f.activos != f.inactivos) {                         // si ambos o ninguno: sin filtro de estado
            where.append(f.activos ? " AND p.activo = 1" : " AND p.activo = 0");
        }
        if (f.posicion != null) {
            where.append(" AND p.posicion = ?");
            args.add(f.posicion.name());
        }

        String sql = SELECT_BASE + where + ORDEN;
        return leerLista(helper.getReadableDatabase().rawQuery(sql, args.toArray(new String[0])));
    }

    /**
     * Guía 4, paso 6: personas activas que se pueden vincular a un usuario.
     * Al editar, la persona del propio usuario (incluirId) también aparece aunque ya tenga usuario.
     */
    public List<Persona> listarSinUsuario(String texto, long incluirId) {
        StringBuilder sql = new StringBuilder(SELECT_BASE)
                .append("WHERE p.activo = 1 AND (u.id IS NULL OR p.id = ?)");
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(incluirId));
        if (texto != null && !texto.trim().isEmpty()) {
            String patron = "%" + texto.trim() + "%";
            sql.append(" AND (p.dni LIKE ? OR (p.nombre || ' ' || p.apellidos) LIKE ?)");
            args.add(patron);
            args.add(patron);
        }
        sql.append(ORDEN).append(" LIMIT 20");
        return leerLista(helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0])));
    }

    /** Guía 3, paso 3. excluirId = 0 en un registro nuevo. */
    public boolean existeDni(String dni, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM persona WHERE dni = ? AND id <> ? LIMIT 1",
                new String[]{dni, String.valueOf(excluirId)})) {
            return c.moveToFirst();
        }
    }

    /** Módulo de equipos: ¿esta persona es la delegada de algún equipo? */
    public boolean tieneEquipo(String dni) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM equipo WHERE dni_delegado = ? LIMIT 1", new String[]{dni})) {
            return c.moveToFirst();
        }
    }

    /** Guía 3, paso 6: los cuatro totales de Inicio en una sola consulta. */
    public ResumenInicio resumen() {
        String sql =
                "SELECT " +
                " COALESCE(SUM(es_jugador), 0)," +
                " COALESCE(SUM(es_delegado), 0)," +
                " COALESCE(SUM(CASE WHEN fecha_nacimiento > date('now','localtime','-18 years') THEN 1 ELSE 0 END), 0)," +
                " COALESCE(SUM(CASE WHEN NOT EXISTS (SELECT 1 FROM usuario u WHERE u.persona_id = persona.id) THEN 1 ELSE 0 END), 0) " +
                "FROM persona WHERE activo = 1";
        ResumenInicio r = new ResumenInicio();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, null)) {
            if (c.moveToFirst()) {
                r.jugadores = c.getInt(0);
                r.delegados = c.getInt(1);
                r.menoresDeEdad = c.getInt(2);
                r.sinAcceso = c.getInt(3);
            }
        }
        return r;
    }

    /** Ejercicio G3-1: cantidad de personas activas por posición. */
    public Map<String, Integer> contarPorPosicion() {
        Map<String, Integer> r = new LinkedHashMap<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT posicion, COUNT(*) FROM persona WHERE activo = 1 AND posicion IS NOT NULL " +
                "GROUP BY posicion ORDER BY posicion", null)) {
            while (c.moveToNext()) r.put(c.getString(0), c.getInt(1));
        }
        return r;
    }

    // -------------------------------------------------------------- escritura

    public long insertar(Persona p) {
        return helper.getWritableDatabase().insertOrThrow(PersonaT.TABLA, null, aValores(p));
    }

    public void actualizar(Persona p) {
        helper.getWritableDatabase().update(PersonaT.TABLA, aValores(p),
                PersonaT.ID + " = ?", new String[]{String.valueOf(p.id)});
    }

    public void actualizarFoto(long personaId, String ruta) {
        ContentValues v = new ContentValues();
        v.put(PersonaT.FOTO, ruta);
        helper.getWritableDatabase().update(PersonaT.TABLA, v,
                PersonaT.ID + " = ?", new String[]{String.valueOf(personaId)});
    }

    /**
     * Guía 3, paso 5: borrado lógico. Al desactivar a la persona también se desactiva su usuario,
     * y ambos cambios van en una transacción: o se aplican los dos o ninguno.
     * Al activar, el usuario NO se reactiva solo (lo decide el administrador en Usuarios).
     */
    public void cambiarEstado(long personaId, boolean activo) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put(PersonaT.ACTIVO, activo ? 1 : 0);
            db.update(PersonaT.TABLA, v, PersonaT.ID + " = ?", new String[]{String.valueOf(personaId)});

            if (!activo) {
                ContentValues vu = new ContentValues();
                vu.put(UsuarioT.ACTIVO, 0);
                db.update(UsuarioT.TABLA, vu, UsuarioT.PERSONA_ID + " = ?", new String[]{String.valueOf(personaId)});
            }
            db.setTransactionSuccessful();      // sin esta línea, endTransaction() deshace todo
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Ejercicio G3-2: borrado físico solo de personas inactivas que no tienen usuario.
     * El borrado físico conviene cuando el dato nunca tuvo uso (alta por error) o hay obligación legal de eliminarlo;
     * el lógico, cuando debe conservarse el historial y las referencias.
     */
    public int eliminarInactivosSinUsuario() {
        return helper.getWritableDatabase().delete(PersonaT.TABLA,
                PersonaT.ACTIVO + " = 0 AND " + PersonaT.ID + " NOT IN " +
                "(SELECT " + UsuarioT.PERSONA_ID + " FROM " + UsuarioT.TABLA + " WHERE " + UsuarioT.PERSONA_ID + " IS NOT NULL)",
                null);
    }

    // --------------------------------------------------------------- mapeo

    /** Guía 3, paso 4: persona -> ContentValues con las columnas editables. */
    static ContentValues aValores(Persona p) {
        ContentValues v = new ContentValues();
        v.put(PersonaT.DNI, p.dni);
        v.put(PersonaT.NOMBRE, p.nombre);
        v.put(PersonaT.APELLIDOS, p.apellidos);
        v.put(PersonaT.FECHA_NACIMIENTO, p.fechaNacimiento);
        v.put(PersonaT.ACTIVO, p.activo ? 1 : 0);
        v.put(PersonaT.ES_JUGADOR, p.esJugador ? 1 : 0);
        v.put(PersonaT.ES_DELEGADO, p.esDelegado ? 1 : 0);
        // La posición solo se guarda si es jugador; el teléfono y el correo, solo si es delegado.
        v.put(PersonaT.POSICION, p.esJugador && p.posicion != null ? p.posicion.name() : null);
        v.put(PersonaT.FOTO, p.foto);
        v.put(PersonaT.TELEFONO, p.esDelegado ? p.telefono : null);
        v.put(PersonaT.CORREO, p.esDelegado ? p.correo : null);
        v.put(PersonaT.CONSENTIMIENTO, p.consentimientoAdulto ? 1 : 0);
        v.put(PersonaT.NUMERO_CAMISETA, p.numeroCamiseta);
        return v;
    }

    static List<Persona> leerLista(Cursor c) {
        List<Persona> lista = new ArrayList<>();
        try {
            int iId = c.getColumnIndexOrThrow(PersonaT.ID);
            int iDni = c.getColumnIndexOrThrow(PersonaT.DNI);
            int iNombre = c.getColumnIndexOrThrow(PersonaT.NOMBRE);
            int iApellidos = c.getColumnIndexOrThrow(PersonaT.APELLIDOS);
            int iNac = c.getColumnIndexOrThrow(PersonaT.FECHA_NACIMIENTO);
            int iActivo = c.getColumnIndexOrThrow(PersonaT.ACTIVO);
            int iJug = c.getColumnIndexOrThrow(PersonaT.ES_JUGADOR);
            int iDel = c.getColumnIndexOrThrow(PersonaT.ES_DELEGADO);
            int iPos = c.getColumnIndexOrThrow(PersonaT.POSICION);
            int iFoto = c.getColumnIndexOrThrow(PersonaT.FOTO);
            int iTel = c.getColumnIndexOrThrow(PersonaT.TELEFONO);
            int iCorreo = c.getColumnIndexOrThrow(PersonaT.CORREO);
            int iCons = c.getColumnIndexOrThrow(PersonaT.CONSENTIMIENTO);
            int iCamiseta = c.getColumnIndexOrThrow(PersonaT.NUMERO_CAMISETA);
            int iReg = c.getColumnIndexOrThrow(PersonaT.FECHA_REGISTRO);
            int iAcceso = c.getColumnIndexOrThrow("tiene_acceso");
            while (c.moveToNext()) {
                Persona p = new Persona();
                p.id = c.getLong(iId);
                p.dni = c.getString(iDni);
                p.nombre = c.getString(iNombre);
                p.apellidos = c.getString(iApellidos);
                p.fechaNacimiento = c.getString(iNac);
                p.activo = c.getInt(iActivo) == 1;
                p.esJugador = c.getInt(iJug) == 1;
                p.esDelegado = c.getInt(iDel) == 1;
                p.posicion = Posicion.desde(c.getString(iPos));
                p.foto = c.getString(iFoto);
                p.telefono = c.getString(iTel);
                p.correo = c.getString(iCorreo);
                p.consentimientoAdulto = c.getInt(iCons) == 1;
                p.numeroCamiseta = c.isNull(iCamiseta) ? null : c.getInt(iCamiseta);
                p.fechaRegistro = c.getString(iReg);
                p.tieneAcceso = c.getInt(iAcceso) == 1;
                lista.add(p);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
