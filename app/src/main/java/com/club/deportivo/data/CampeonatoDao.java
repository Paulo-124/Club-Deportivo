package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.EstadoCampeonato;
import java.util.ArrayList;
import java.util.List;

/** Consultas y cambios sobre la tabla campeonato. */
public class CampeonatoDao {

    static final String SELECT_BASE =
            "SELECT c.*, (SELECT COUNT(*) FROM inscripcion_equipo i WHERE i.id_campeonato = c.id_campeonato) AS total_equipos " +
            "FROM campeonato c ";

    private final DbHelper helper;

    public CampeonatoDao(Context contexto) {
        this.helper = DbHelper.getInstance(contexto);
    }

    /** Los más recientes primero. */
    public List<Campeonato> listar() {
        return leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "ORDER BY c.fecha_inicio DESC, c.denominacion COLLATE NOCASE", null));
    }

    public Campeonato obtener(long id) {
        List<Campeonato> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE c.id_campeonato = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /** Campeonatos en los que el equipo aún puede inscribirse: PROGRAMADO y sin inscripción previa. */
    public List<Campeonato> disponiblesPara(long equipoId) {
        return leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE c.estado = 'PROGRAMADO' AND c.id_campeonato NOT IN " +
                "(SELECT id_campeonato FROM inscripcion_equipo WHERE id_equipo = ?) " +
                "ORDER BY c.fecha_inicio", new String[]{String.valueOf(equipoId)}));
    }

    public boolean existe(String denominacion, String temporada, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM campeonato WHERE denominacion = ? COLLATE NOCASE AND temporada = ? COLLATE NOCASE " +
                "AND id_campeonato <> ? LIMIT 1",
                new String[]{denominacion.trim(), temporada.trim(), String.valueOf(excluirId)})) {
            return c.moveToFirst();
        }
    }

    public long insertar(Campeonato c) {
        return helper.getWritableDatabase().insertOrThrow(CampeonatoT.TABLA, null, aValores(c));
    }

    public void actualizar(Campeonato c) {
        helper.getWritableDatabase().update(CampeonatoT.TABLA, aValores(c),
                CampeonatoT.ID + " = ?", new String[]{String.valueOf(c.id)});
    }

    /** Borrado físico: las inscripciones del campeonato se eliminan solas (ON DELETE CASCADE). */
    public void eliminar(long id) {
        helper.getWritableDatabase().delete(CampeonatoT.TABLA, CampeonatoT.ID + " = ?", new String[]{String.valueOf(id)});
    }

    static ContentValues aValores(Campeonato c) {
        ContentValues v = new ContentValues();
        v.put(CampeonatoT.DENOMINACION, c.denominacion.trim());
        v.put(CampeonatoT.TEMPORADA, c.temporada.trim());
        v.put(CampeonatoT.ANIO, c.anio);
        v.put(CampeonatoT.FECHA_INICIO, c.fechaInicio);
        v.put(CampeonatoT.FECHA_FIN, c.fechaFin);
        v.put(CampeonatoT.PUNTOS_VICTORIA, c.puntosVictoria);
        v.put(CampeonatoT.PUNTOS_EMPATE, c.puntosEmpate);
        v.put(CampeonatoT.ESTADO, c.estado.name());
        return v;
    }

    static List<Campeonato> leerLista(Cursor cur) {
        List<Campeonato> lista = new ArrayList<>();
        try {
            int iId = cur.getColumnIndexOrThrow(CampeonatoT.ID);
            int iDen = cur.getColumnIndexOrThrow(CampeonatoT.DENOMINACION);
            int iTemp = cur.getColumnIndexOrThrow(CampeonatoT.TEMPORADA);
            int iAnio = cur.getColumnIndexOrThrow(CampeonatoT.ANIO);
            int iIni = cur.getColumnIndexOrThrow(CampeonatoT.FECHA_INICIO);
            int iFin = cur.getColumnIndexOrThrow(CampeonatoT.FECHA_FIN);
            int iPv = cur.getColumnIndexOrThrow(CampeonatoT.PUNTOS_VICTORIA);
            int iPe = cur.getColumnIndexOrThrow(CampeonatoT.PUNTOS_EMPATE);
            int iEst = cur.getColumnIndexOrThrow(CampeonatoT.ESTADO);
            int iTot = cur.getColumnIndexOrThrow("total_equipos");
            while (cur.moveToNext()) {
                Campeonato c = new Campeonato();
                c.id = cur.getLong(iId);
                c.denominacion = cur.getString(iDen);
                c.temporada = cur.getString(iTemp);
                c.anio = cur.getInt(iAnio);
                c.fechaInicio = cur.getString(iIni);
                c.fechaFin = cur.getString(iFin);
                c.puntosVictoria = cur.getInt(iPv);
                c.puntosEmpate = cur.getInt(iPe);
                c.estado = EstadoCampeonato.valueOf(cur.getString(iEst));
                c.totalEquipos = cur.getInt(iTot);
                lista.add(c);
            }
        } finally {
            cur.close();
        }
        return lista;
    }
}
