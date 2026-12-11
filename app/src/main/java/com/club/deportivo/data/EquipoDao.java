package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.Persona;
import java.util.ArrayList;
import java.util.List;

/** Consultas y cambios sobre la tabla equipo. */
public class EquipoDao {

    /** Une el equipo con su delegado (persona) y cuenta sus inscripciones. Termina en espacio. */
    static final String SELECT_BASE =
            "SELECT e.*, p.id AS delegado_persona_id, (p.nombre || ' ' || p.apellidos) AS delegado_nombre, " +
            "p.activo AS delegado_activo, " +
            "(SELECT COUNT(*) FROM inscripcion_equipo i WHERE i.id_equipo = e.id_equipo) AS total_inscripciones " +
            "FROM equipo e JOIN persona p ON p.dni = e.dni_delegado ";

    private final DbHelper helper;

    public EquipoDao(Context contexto) {
        this.helper = DbHelper.getInstance(contexto);
    }

    public List<Equipo> listar(String texto) {
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        List<String> args = new ArrayList<>();
        if (texto != null && !texto.trim().isEmpty()) {
            sql.append("WHERE (e.nombre LIKE ? OR p.nombre || ' ' || p.apellidos LIKE ?) ");
            String patron = "%" + texto.trim() + "%";
            args.add(patron);
            args.add(patron);
        }
        sql.append("ORDER BY e.estado, e.nombre COLLATE NOCASE");
        return leerLista(helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0])));
    }

    public Equipo obtener(long id) {
        List<Equipo> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE e.id_equipo = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /** El equipo que representa esa persona (null si no representa a ninguno). */
    public Equipo obtenerPorPersonaId(long personaId) {
        List<Equipo> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE p.id = ?", new String[]{String.valueOf(personaId)}));
        return r.isEmpty() ? null : r.get(0);
    }

    public boolean existeNombre(String nombre, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM equipo WHERE nombre = ? COLLATE NOCASE AND id_equipo <> ? LIMIT 1",
                new String[]{nombre.trim(), String.valueOf(excluirId)})) {
            return c.moveToFirst();
        }
    }

    /**
     * Delegados que se pueden asignar: activos y sin equipo. Al editar, el delegado del propio equipo
     * (incluirEquipoId) también aparece, aunque ya tenga equipo.
     */
    public List<Persona> delegadosDisponibles(long incluirEquipoId) {
        String sql = PersonaDao.SELECT_BASE +
                "WHERE p.es_delegado = 1 AND p.activo = 1 AND (" +
                " p.dni NOT IN (SELECT dni_delegado FROM equipo)" +
                " OR p.dni IN (SELECT dni_delegado FROM equipo WHERE id_equipo = ?))" +
                PersonaDao.ORDEN;
        return PersonaDao.leerLista(helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(incluirEquipoId)}));
    }

    public long insertar(Equipo e) {
        return helper.getWritableDatabase().insertOrThrow(EquipoT.TABLA, null, aValores(e));
    }

    public void actualizar(Equipo e) {
        helper.getWritableDatabase().update(EquipoT.TABLA, aValores(e),
                EquipoT.ID + " = ?", new String[]{String.valueOf(e.id)});
    }

    public void actualizarLogotipo(long equipoId, String ruta) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.LOGOTIPO_URL, ruta);
        helper.getWritableDatabase().update(EquipoT.TABLA, v,
                EquipoT.ID + " = ?", new String[]{String.valueOf(equipoId)});
    }

    public void cambiarEstado(long equipoId, EstadoEquipo estado) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.ESTADO, estado.name());
        helper.getWritableDatabase().update(EquipoT.TABLA, v,
                EquipoT.ID + " = ?", new String[]{String.valueOf(equipoId)});
    }

    static ContentValues aValores(Equipo e) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.DNI_DELEGADO, e.dniDelegado);
        v.put(EquipoT.NOMBRE, e.nombre.trim());
        v.put(EquipoT.LOGOTIPO_URL, e.logotipoUrl);
        v.put(EquipoT.ESTADO, e.estado.name());
        return v;
    }

    static List<Equipo> leerLista(Cursor c) {
        List<Equipo> lista = new ArrayList<>();
        try {
            int iId = c.getColumnIndexOrThrow(EquipoT.ID);
            int iDni = c.getColumnIndexOrThrow(EquipoT.DNI_DELEGADO);
            int iNombre = c.getColumnIndexOrThrow(EquipoT.NOMBRE);
            int iLogo = c.getColumnIndexOrThrow(EquipoT.LOGOTIPO_URL);
            int iEstado = c.getColumnIndexOrThrow(EquipoT.ESTADO);
            int iPid = c.getColumnIndexOrThrow("delegado_persona_id");
            int iDNombre = c.getColumnIndexOrThrow("delegado_nombre");
            int iDActivo = c.getColumnIndexOrThrow("delegado_activo");
            int iTotal = c.getColumnIndexOrThrow("total_inscripciones");
            while (c.moveToNext()) {
                Equipo e = new Equipo();
                e.id = c.getLong(iId);
                e.dniDelegado = c.getString(iDni);
                e.nombre = c.getString(iNombre);
                e.logotipoUrl = c.getString(iLogo);
                e.estado = EstadoEquipo.valueOf(c.getString(iEstado));
                e.delegadoPersonaId = c.getLong(iPid);
                e.delegadoNombre = c.getString(iDNombre);
                e.delegadoActivo = c.getInt(iDActivo) == 1;
                e.totalInscripciones = c.getInt(iTotal);
                lista.add(e);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
