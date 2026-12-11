package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.data.DbContract.InscripcionT;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.data.DbContract.UsuarioT;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.model.Rol;
import com.club.deportivo.util.PasswordUtils;
import java.time.LocalDate;

/** Crea la base club.db con el administrador inicial y los datos de prueba (Anexo A). */
public class DbHelper extends SQLiteOpenHelper {

    static final String ADMIN_EMAIL = "admin@club.pe";
    static final String ADMIN_CLAVE_INICIAL = "Admin123";
    /** Poner en false para entregar la app sin datos de ejemplo. */
    static final boolean CARGAR_DATOS_DE_PRUEBA = true;

    private static DbHelper instancia;

    public static synchronized DbHelper getInstance(Context contexto) {
        if (instancia == null) instancia = new DbHelper(contexto.getApplicationContext());
        return instancia;
    }

    private DbHelper(Context contexto) {
        super(contexto, DbContract.DB_NOMBRE, null, DbContract.DB_VERSION);
    }

    /** Guía 1, paso 6: SQLite trae las claves foráneas desactivadas. */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    /** Guía 1, paso 7. Solo se ejecuta la primera vez (cuando club.db no existe). */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DbContract.SQL_CREAR_PERSONA);   // persona primero: usuario la referencia
        db.execSQL(DbContract.SQL_CREAR_USUARIO);
        db.execSQL(DbContract.SQL_INDICE_PERSONA_NOMBRE);
        db.execSQL(DbContract.SQL_CREAR_EQUIPO);
        db.execSQL(DbContract.SQL_CREAR_CAMPEONATO);
        db.execSQL(DbContract.SQL_CREAR_INSCRIPCION);
        db.execSQL(DbContract.SQL_INDICE_INSCRIPCION_EQUIPO);

        insertarUsuario(db, ADMIN_EMAIL, ADMIN_CLAVE_INICIAL, Rol.ADMIN, null, true);

        if (CARGAR_DATOS_DE_PRUEBA) {
            cargarDatosDePrueba(db);
        }
    }

    /** Guía 1, paso 8: estrategia simple, borrar todo y volver a crearlo. */
    @Override
    public void onUpgrade(SQLiteDatabase db, int versionVieja, int versionNueva) {
        db.execSQL("DROP TABLE IF EXISTS " + InscripcionT.TABLA);   // primero las tablas que dependen de otras
        db.execSQL("DROP TABLE IF EXISTS " + EquipoT.TABLA);
        db.execSQL("DROP TABLE IF EXISTS " + CampeonatoT.TABLA);
        db.execSQL("DROP TABLE IF EXISTS " + UsuarioT.TABLA);   // usuario depende de persona
        db.execSQL("DROP TABLE IF EXISTS " + PersonaT.TABLA);
        onCreate(db);
    }

    private void cargarDatosDePrueba(SQLiteDatabase db) {
        // Diego es menor de edad (15 años) calculado con la fecha de hoy, para que no deje de serlo con el tiempo.
        String nacDiego = LocalDate.now().minusYears(15).minusDays(40).toString();

        long carlos = insertarPersona(db, "45781236", "Carlos", "Ramírez Torres", "1998-05-12", true, true, false, Posicion.PORTERO, null, null, false);
        insertarPersona(db, "47125896", "Luis", "Fernández Quispe", "2000-03-20", true, true, false, Posicion.DEFENSA, null, null, false);
        insertarPersona(db, "48963214", "Miguel", "Castillo Rojas", "1999-08-02", true, true, false, Posicion.MEDIOCAMPISTA, null, null, false);
        insertarPersona(db, "72365418", "Diego", "Huamán Flores", nacDiego, true, true, false, Posicion.DELANTERO, null, null, true);
        insertarPersona(db, "46325871", "Jorge", "Salazar Vega", "1996-11-30", true, true, false, Posicion.DEFENSA, null, null, false);
        long rosa = insertarPersona(db, "41236987", "Rosa", "Mendoza Paredes", "1985-04-18", true, false, true, null, "987654321", "rosa.mendoza@club.pe", false);
        insertarPersona(db, "40125478", "Pedro", "Gutiérrez Lara", "1990-01-09", true, true, true, Posicion.MEDIOCAMPISTA, "912345678", "pedro.gutierrez@club.pe", false);
        insertarPersona(db, "45896321", "Andrés", "Vargas Ríos", "1997-07-25", false, true, false, Posicion.DELANTERO, null, null, false);

        insertarUsuario(db, "delegado@club.pe", "Delegado123", Rol.DELEGADO, rosa, false);
        insertarUsuario(db, "jugador@club.pe", "Jugador123", Rol.JUGADOR, carlos, false);

        cargarEquiposYCampeonatos(db);
    }

    /** Módulo de inscripción: dos equipos y dos campeonatos. La fecha de los campeonatos se calcula con la de hoy. */
    private void cargarEquiposYCampeonatos(SQLiteDatabase db) {
        long halcones = insertarEquipo(db, "41236987", "Halcones FC");
        insertarEquipo(db, "40125478", "Tigres del Sur");

        LocalDate hoy = LocalDate.now();
        long clausura = insertarCampeonato(db, "Liga Clausura", "2025-II", hoy.getYear() - 1,
                hoy.minusDays(400), hoy.minusDays(300), "FINALIZADO");
        insertarCampeonato(db, "Copa Apertura", hoy.getYear() + "-I", hoy.getYear(),
                hoy.plusDays(30), hoy.plusDays(120), "PROGRAMADO");

        // Halcones jugó la Liga Clausura; la inscribió el administrador (usuario 1).
        ContentValues v = new ContentValues();
        v.put(InscripcionT.ID_CAMPEONATO, clausura);
        v.put(InscripcionT.ID_EQUIPO, halcones);
        v.put(InscripcionT.REGISTRADO_POR, 1);
        db.insertOrThrow(InscripcionT.TABLA, null, v);
    }

    static long insertarEquipo(SQLiteDatabase db, String dniDelegado, String nombre) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.DNI_DELEGADO, dniDelegado);
        v.put(EquipoT.NOMBRE, nombre);
        return db.insertOrThrow(EquipoT.TABLA, null, v);
    }

    static long insertarCampeonato(SQLiteDatabase db, String denominacion, String temporada, int anio,
                                   LocalDate inicio, LocalDate fin, String estado) {
        ContentValues v = new ContentValues();
        v.put(CampeonatoT.DENOMINACION, denominacion);
        v.put(CampeonatoT.TEMPORADA, temporada);
        v.put(CampeonatoT.ANIO, anio);
        v.put(CampeonatoT.FECHA_INICIO, inicio.toString());
        v.put(CampeonatoT.FECHA_FIN, fin.toString());
        v.put(CampeonatoT.ESTADO, estado);
        return db.insertOrThrow(CampeonatoT.TABLA, null, v);   // puntos 3 y 1 por defecto
    }

    /** Guía 1, paso 9. No se agregan ID ni FECHA_REGISTRO: la base los completa sola. */
    static long insertarPersona(SQLiteDatabase db, String dni, String nombre, String apellidos, String fechaNacimiento,
                                boolean activo, boolean jugador, boolean delegado, Posicion posicion,
                                String telefono, String correo, boolean consentimiento) {
        ContentValues v = new ContentValues();
        v.put(PersonaT.DNI, dni);
        v.put(PersonaT.NOMBRE, nombre);
        v.put(PersonaT.APELLIDOS, apellidos);
        v.put(PersonaT.FECHA_NACIMIENTO, fechaNacimiento);
        v.put(PersonaT.ACTIVO, activo ? 1 : 0);
        v.put(PersonaT.ES_JUGADOR, jugador ? 1 : 0);
        v.put(PersonaT.ES_DELEGADO, delegado ? 1 : 0);
        v.put(PersonaT.POSICION, posicion == null ? null : posicion.name());
        v.put(PersonaT.TELEFONO, telefono);
        v.put(PersonaT.CORREO, correo);
        v.put(PersonaT.CONSENTIMIENTO, consentimiento ? 1 : 0);
        return db.insertOrThrow(PersonaT.TABLA, null, v);
    }

    static long insertarUsuario(SQLiteDatabase db, String email, String clave, Rol rol, Long personaId, boolean debeCambiar) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = new ContentValues();
        v.put(UsuarioT.EMAIL, email);
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(clave, salt));
        v.put(UsuarioT.ROL, rol.name());
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, debeCambiar ? 1 : 0);
        if (personaId == null) v.putNull(UsuarioT.PERSONA_ID); else v.put(UsuarioT.PERSONA_ID, personaId);
        return db.insertOrThrow(UsuarioT.TABLA, null, v);
    }
}
