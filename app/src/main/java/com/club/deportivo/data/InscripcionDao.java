package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.club.deportivo.data.DbContract.InscripcionT;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.Inscripcion;
import com.club.deportivo.model.ResultadoInscripcion;
import java.util.ArrayList;
import java.util.List;

/** Inscripciones de equipos en campeonatos. */
public class InscripcionDao {

    private static final String SELECT_BASE =
            "SELECT i.*, (c.denominacion || ' ' || c.temporada) AS campeonato_titulo, c.estado AS campeonato_estado, " +
            "e.nombre AS equipo_nombre, u.email AS registrado_por_email " +
            "FROM inscripcion_equipo i " +
            "JOIN campeonato c ON c.id_campeonato = i.id_campeonato " +
            "JOIN equipo e ON e.id_equipo = i.id_equipo " +
            "JOIN usuario u ON u.id = i.registrado_por ";

    private final DbHelper helper;

    public InscripcionDao(Context contexto) {
        this.helper = DbHelper.getInstance(contexto);
    }

    public List<Inscripcion> listarPorEquipo(long equipoId) {
        return leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE i.id_equipo = ? ORDER BY i.fecha_inscripcion DESC, c.denominacion",
                new String[]{String.valueOf(equipoId)}));
    }

    public List<Inscripcion> listarPorCampeonato(long campeonatoId) {
        return leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE i.id_campeonato = ? ORDER BY e.nombre COLLATE NOCASE",
                new String[]{String.valueOf(campeonatoId)}));
    }

    /**
     * Inscribe un equipo. Las reglas se comprueban y se inserta dentro de una transacción,
     * para que nadie cambie el estado del equipo o del campeonato entre la comprobación y el INSERT.
     */
    public ResultadoInscripcion inscribir(long campeonatoId, long equipoId, long usuarioId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!esValor(db, "SELECT estado FROM equipo WHERE id_equipo = ?", equipoId, "ACTIVO")) {
                return ResultadoInscripcion.EQUIPO_INACTIVO;
            }
            if (!esValor(db, "SELECT estado FROM campeonato WHERE id_campeonato = ?", campeonatoId, "PROGRAMADO")) {
                return ResultadoInscripcion.CAMPEONATO_CERRADO;
            }
            try (Cursor c = db.rawQuery("SELECT 1 FROM inscripcion_equipo WHERE id_campeonato = ? AND id_equipo = ?",
                    new String[]{String.valueOf(campeonatoId), String.valueOf(equipoId)})) {
                if (c.moveToFirst()) return ResultadoInscripcion.YA_INSCRITO;
            }
            ContentValues v = new ContentValues();
            v.put(InscripcionT.ID_CAMPEONATO, campeonatoId);
            v.put(InscripcionT.ID_EQUIPO, equipoId);
            v.put(InscripcionT.REGISTRADO_POR, usuarioId);       // quién la registró; la fecha la pone la base
            db.insertOrThrow(InscripcionT.TABLA, null, v);
            db.setTransactionSuccessful();
            return ResultadoInscripcion.OK;
        } finally {
            db.endTransaction();
        }
    }

    /** Anula la inscripción solo si el campeonato sigue PROGRAMADO. Devuelve true si se anuló. */
    public boolean anular(long campeonatoId, long equipoId) {
        int filas = helper.getWritableDatabase().delete(InscripcionT.TABLA,
                InscripcionT.ID_CAMPEONATO + " = ? AND " + InscripcionT.ID_EQUIPO + " = ? AND " +
                InscripcionT.ID_CAMPEONATO + " IN (SELECT id_campeonato FROM campeonato WHERE estado = 'PROGRAMADO')",
                new String[]{String.valueOf(campeonatoId), String.valueOf(equipoId)});
        return filas > 0;
    }

    private static boolean esValor(SQLiteDatabase db, String sql, long id, String esperado) {
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(id)})) {
            return c.moveToFirst() && esperado.equals(c.getString(0));
        }
    }

    private static List<Inscripcion> leerLista(Cursor c) {
        List<Inscripcion> lista = new ArrayList<>();
        try {
            int iCamp = c.getColumnIndexOrThrow(InscripcionT.ID_CAMPEONATO);
            int iEq = c.getColumnIndexOrThrow(InscripcionT.ID_EQUIPO);
            int iFecha = c.getColumnIndexOrThrow(InscripcionT.FECHA_INSCRIPCION);
            int iReg = c.getColumnIndexOrThrow(InscripcionT.REGISTRADO_POR);
            int iTit = c.getColumnIndexOrThrow("campeonato_titulo");
            int iEst = c.getColumnIndexOrThrow("campeonato_estado");
            int iNom = c.getColumnIndexOrThrow("equipo_nombre");
            int iMail = c.getColumnIndexOrThrow("registrado_por_email");
            while (c.moveToNext()) {
                Inscripcion i = new Inscripcion();
                i.idCampeonato = c.getLong(iCamp);
                i.idEquipo = c.getLong(iEq);
                i.fechaInscripcion = c.getString(iFecha);
                i.registradoPor = c.getLong(iReg);
                i.campeonatoTitulo = c.getString(iTit);
                i.campeonatoEstado = EstadoCampeonato.valueOf(c.getString(iEst));
                i.equipoNombre = c.getString(iNom);
                i.registradoPorEmail = c.getString(iMail);
                lista.add(i);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
