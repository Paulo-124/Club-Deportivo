package com.club.deportivo.data;

/**
 * Nombres de tablas y columnas, y sentencias SQL de creación.
 * Centralizarlos aquí evita errores de tipeo en las consultas.
 */
public final class DbContract {

    public static final String DB_NOMBRE = "club.db";
    /**
     * Subir este número cuando cambie el esquema (ver DbHelper.onUpgrade).
     * 1 = guía 1 · 2 = + numero_camiseta (ejercicio G1) · 3 = + ultimo_ingreso (ejercicio G2) · 4 = + módulo de inscripción de equipos.
     */
    public static final int DB_VERSION = 4;

    private DbContract() { }

    public static final class PersonaT {
        public static final String TABLA = "persona";
        public static final String ID = "id";
        public static final String DNI = "dni";
        public static final String NOMBRE = "nombre";
        public static final String APELLIDOS = "apellidos";
        public static final String FECHA_NACIMIENTO = "fecha_nacimiento";
        public static final String ACTIVO = "activo";
        public static final String ES_JUGADOR = "es_jugador";
        public static final String ES_DELEGADO = "es_delegado";
        public static final String POSICION = "posicion";
        public static final String FOTO = "foto";
        public static final String TELEFONO = "telefono";
        public static final String CORREO = "correo";
        public static final String CONSENTIMIENTO = "consentimiento_adulto";
        public static final String NUMERO_CAMISETA = "numero_camiseta";
        public static final String FECHA_REGISTRO = "fecha_registro";

        private PersonaT() { }
    }

    public static final class UsuarioT {
        public static final String TABLA = "usuario";
        public static final String ID = "id";
        public static final String EMAIL = "email";
        public static final String PASSWORD_HASH = "password_hash";
        public static final String PASSWORD_SALT = "password_salt";
        public static final String ROL = "rol";
        public static final String ACTIVO = "activo";
        public static final String DEBE_CAMBIAR_CLAVE = "debe_cambiar_clave";
        public static final String PERSONA_ID = "persona_id";
        public static final String FECHA_REGISTRO = "fecha_registro";
        public static final String ULTIMO_INGRESO = "ultimo_ingreso";

        private UsuarioT() { }
    }


    // ------------------------------------------------ Módulo de inscripción de equipos
    public static final class EquipoT {
        public static final String TABLA = "equipo";
        public static final String ID = "id_equipo";
        public static final String DNI_DELEGADO = "dni_delegado";
        public static final String NOMBRE = "nombre";
        public static final String LOGOTIPO_URL = "logotipo_url";
        public static final String ESTADO = "estado";

        private EquipoT() { }
    }

    public static final class CampeonatoT {
        public static final String TABLA = "campeonato";
        public static final String ID = "id_campeonato";
        public static final String DENOMINACION = "denominacion";
        public static final String TEMPORADA = "temporada";
        public static final String ANIO = "anio";
        public static final String FECHA_INICIO = "fecha_inicio";
        public static final String FECHA_FIN = "fecha_fin";
        public static final String PUNTOS_VICTORIA = "puntos_victoria";
        public static final String PUNTOS_EMPATE = "puntos_empate";
        public static final String ESTADO = "estado";

        private CampeonatoT() { }
    }

    public static final class InscripcionT {
        public static final String TABLA = "inscripcion_equipo";
        public static final String ID_CAMPEONATO = "id_campeonato";
        public static final String ID_EQUIPO = "id_equipo";
        public static final String FECHA_INSCRIPCION = "fecha_inscripcion";
        public static final String REGISTRADO_POR = "registrado_por";

        private InscripcionT() { }
    }

    // Guía 1, paso 4. telefono y correo admiten NULL (solo los delegados los tienen); UNIQUE
    // permite varios NULL en SQLite, así que no choca entre jugadores.
    static final String SQL_CREAR_PERSONA =
            "CREATE TABLE " + PersonaT.TABLA + " (" +
            " " + PersonaT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
            " " + PersonaT.DNI + " TEXT NOT NULL UNIQUE CHECK (length(" + PersonaT.DNI + ") = 8)," +
            " " + PersonaT.NOMBRE + " TEXT NOT NULL," +
            " " + PersonaT.APELLIDOS + " TEXT NOT NULL," +
            " " + PersonaT.FECHA_NACIMIENTO + " TEXT NOT NULL," +
            " " + PersonaT.ACTIVO + " INTEGER NOT NULL DEFAULT 1 CHECK (" + PersonaT.ACTIVO + " IN (0,1))," +
            " " + PersonaT.ES_JUGADOR + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.ES_JUGADOR + " IN (0,1))," +
            " " + PersonaT.ES_DELEGADO + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.ES_DELEGADO + " IN (0,1))," +
            " " + PersonaT.POSICION + " TEXT CHECK (" + PersonaT.POSICION + " IN ('PORTERO','DEFENSA','MEDIOCAMPISTA','DELANTERO'))," +
            " " + PersonaT.FOTO + " TEXT," +
            " " + PersonaT.TELEFONO + " TEXT UNIQUE CHECK (" + PersonaT.TELEFONO + " IS NULL OR length(" + PersonaT.TELEFONO + ") = 9)," +
            " " + PersonaT.CORREO + " TEXT UNIQUE," +
            " " + PersonaT.CONSENTIMIENTO + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.CONSENTIMIENTO + " IN (0,1))," +
            " " + PersonaT.NUMERO_CAMISETA + " INTEGER CHECK (" + PersonaT.NUMERO_CAMISETA + " BETWEEN 1 AND 99)," +
            " " + PersonaT.FECHA_REGISTRO + " TEXT NOT NULL DEFAULT (datetime('now','localtime'))," +
            " CHECK (" + PersonaT.ES_JUGADOR + " = 1 OR " + PersonaT.ES_DELEGADO + " = 1)" +
            ")";

    // Guía 1, paso 5
    static final String SQL_CREAR_USUARIO =
            "CREATE TABLE " + UsuarioT.TABLA + " (" +
            " " + UsuarioT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
            " " + UsuarioT.EMAIL + " TEXT NOT NULL UNIQUE COLLATE NOCASE," +
            " " + UsuarioT.PASSWORD_HASH + " TEXT NOT NULL," +
            " " + UsuarioT.PASSWORD_SALT + " TEXT NOT NULL," +
            " " + UsuarioT.ROL + " TEXT NOT NULL CHECK (" + UsuarioT.ROL + " IN ('ADMIN','DELEGADO','JUGADOR'))," +
            " " + UsuarioT.ACTIVO + " INTEGER NOT NULL DEFAULT 1 CHECK (" + UsuarioT.ACTIVO + " IN (0,1))," +
            " " + UsuarioT.DEBE_CAMBIAR_CLAVE + " INTEGER NOT NULL DEFAULT 1 CHECK (" + UsuarioT.DEBE_CAMBIAR_CLAVE + " IN (0,1))," +
            " " + UsuarioT.PERSONA_ID + " INTEGER UNIQUE REFERENCES " + PersonaT.TABLA + "(" + PersonaT.ID + ") ON DELETE SET NULL," +
            " " + UsuarioT.FECHA_REGISTRO + " TEXT NOT NULL DEFAULT (datetime('now','localtime'))," +
            " " + UsuarioT.ULTIMO_INGRESO + " TEXT" +
            ")";

    static final String SQL_INDICE_PERSONA_NOMBRE =
            "CREATE INDEX idx_persona_apellidos ON " + PersonaT.TABLA + " (" + PersonaT.APELLIDOS + ", " + PersonaT.NOMBRE + ")";

    // Equipo: el delegado (dni) representa a un solo equipo (UNIQUE) y debe existir en persona (FK).
    // ON UPDATE CASCADE: si se corrige el DNI de la persona, el equipo lo sigue.
    static final String SQL_CREAR_EQUIPO =
            "CREATE TABLE " + EquipoT.TABLA + " (" +
            " " + EquipoT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
            " " + EquipoT.DNI_DELEGADO + " TEXT NOT NULL UNIQUE REFERENCES " + PersonaT.TABLA + "(" + PersonaT.DNI + ") ON UPDATE CASCADE ON DELETE RESTRICT," +
            " " + EquipoT.NOMBRE + " TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK (length(trim(" + EquipoT.NOMBRE + ")) >= 2)," +
            " " + EquipoT.LOGOTIPO_URL + " TEXT," +
            " " + EquipoT.ESTADO + " TEXT NOT NULL DEFAULT 'ACTIVO' CHECK (" + EquipoT.ESTADO + " IN ('ACTIVO','INACTIVO'))" +
            ")";

    static final String SQL_CREAR_CAMPEONATO =
            "CREATE TABLE " + CampeonatoT.TABLA + " (" +
            " " + CampeonatoT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
            " " + CampeonatoT.DENOMINACION + " TEXT NOT NULL COLLATE NOCASE," +
            " " + CampeonatoT.TEMPORADA + " TEXT NOT NULL COLLATE NOCASE," +
            " " + CampeonatoT.ANIO + " INTEGER NOT NULL CHECK (" + CampeonatoT.ANIO + " BETWEEN 2000 AND 2100)," +
            " " + CampeonatoT.FECHA_INICIO + " TEXT NOT NULL," +
            " " + CampeonatoT.FECHA_FIN + " TEXT NOT NULL," +
            " " + CampeonatoT.PUNTOS_VICTORIA + " INTEGER NOT NULL DEFAULT 3 CHECK (" + CampeonatoT.PUNTOS_VICTORIA + " >= 0)," +
            " " + CampeonatoT.PUNTOS_EMPATE + " INTEGER NOT NULL DEFAULT 1 CHECK (" + CampeonatoT.PUNTOS_EMPATE + " >= 0)," +
            " " + CampeonatoT.ESTADO + " TEXT NOT NULL DEFAULT 'PROGRAMADO' CHECK (" + CampeonatoT.ESTADO + " IN ('PROGRAMADO','EN_CURSO','FINALIZADO'))," +
            " UNIQUE (" + CampeonatoT.DENOMINACION + ", " + CampeonatoT.TEMPORADA + ")," +
            " CHECK (" + CampeonatoT.FECHA_FIN + " >= " + CampeonatoT.FECHA_INICIO + ")," +
            " CHECK (" + CampeonatoT.PUNTOS_VICTORIA + " >= " + CampeonatoT.PUNTOS_EMPATE + ")" +
            ")";

    // Inscripción: clave primaria compuesta (campeonato, equipo) => un equipo no se inscribe dos veces en el mismo campeonato.
    // El campeonato "compone" sus inscripciones (rombo relleno del diagrama): ON DELETE CASCADE.
    static final String SQL_CREAR_INSCRIPCION =
            "CREATE TABLE " + InscripcionT.TABLA + " (" +
            " " + InscripcionT.ID_CAMPEONATO + " INTEGER NOT NULL REFERENCES " + CampeonatoT.TABLA + "(" + CampeonatoT.ID + ") ON DELETE CASCADE," +
            " " + InscripcionT.ID_EQUIPO + " INTEGER NOT NULL REFERENCES " + EquipoT.TABLA + "(" + EquipoT.ID + ") ON DELETE RESTRICT," +
            " " + InscripcionT.FECHA_INSCRIPCION + " TEXT NOT NULL DEFAULT (date('now','localtime'))," +
            " " + InscripcionT.REGISTRADO_POR + " INTEGER NOT NULL REFERENCES " + UsuarioT.TABLA + "(" + UsuarioT.ID + ") ON DELETE RESTRICT," +
            " PRIMARY KEY (" + InscripcionT.ID_CAMPEONATO + ", " + InscripcionT.ID_EQUIPO + ")" +
            ")";

    static final String SQL_INDICE_INSCRIPCION_EQUIPO =
            "CREATE INDEX idx_inscripcion_equipo ON " + InscripcionT.TABLA + " (" + InscripcionT.ID_EQUIPO + ")";
}
