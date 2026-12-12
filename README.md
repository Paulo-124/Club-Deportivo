# ⚽ Club Deportivo – App Android con SQLite

Aplicación Android nativa (Java) para gestionar un club deportivo: personas (jugadores y delegados), usuarios con roles, equipos y su inscripción en campeonatos. Todos los datos se guardan **localmente en SQLite**, sin servidor.

Proyecto académico desarrollado en cuatro guías prácticas (base de datos, login seguro, CRUD y roles) más un módulo adicional de **inscripción de equipos**.

---

## 📋 Contenido

- [Funcionalidades](#-funcionalidades)
- [Roles y permisos](#-roles-y-permisos)
- [Modelo de datos](#-modelo-de-datos)
- [Seguridad](#-seguridad)
- [Tecnologías y versiones](#-tecnologías-y-versiones)
- [Cómo ejecutarlo](#-cómo-ejecutarlo)
- [Usuarios de prueba](#-usuarios-de-prueba)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Capturas](#-capturas)
- [Solución de problemas](#-solución-de-problemas)

---

## ✨ Funcionalidades

**Autenticación y sesión**
- Inicio de sesión con correo y contraseña; la sesión se conserva al cerrar la app.
- Cambio de contraseña obligatorio en el primer ingreso o tras un restablecimiento.
- Bloqueo del botón *Ingresar* durante 30 segundos tras 3 intentos fallidos.

**Personas**
- Listado con búsqueda (nombre, apellidos, DNI), pestañas *Todos / Jugadores / Delegados* y filtros por estado y posición.
- Alta y edición con validaciones: DNI de 8 dígitos y único, consentimiento de un adulto para menores de edad, teléfono y correo obligatorios para delegados, posición para jugadores.
- Foto del jugador desde cámara o galería.
- Borrado **lógico** (activar / desactivar); al desactivar una persona, su usuario también se desactiva dentro de una **transacción**.
- Resumen en *Inicio*: jugadores, delegados, menores de edad y personas sin acceso a la app.

**Usuarios** (solo administrador)
- Alta y edición, restablecimiento de contraseña y vinculación con una persona.
- Reglas: una cuenta sin persona solo puede ser ADMIN; el rol JUGADOR exige una persona jugadora y el rol DELEGADO, una persona delegada; el administrador no puede cambiar su propio rol ni desactivarse.

**Equipos y campeonatos**
- Registro de equipos con logotipo y delegado responsable (un delegado, un equipo).
- Gestión de campeonatos (denominación, temporada, fechas, puntos por victoria y empate, estado).
- Inscripción de equipos en campeonatos, con registro de quién la realizó y cuándo.

---

## 👥 Roles y permisos

| Acción | ADMIN | DELEGADO | JUGADOR |
|---|:---:|:---:|:---:|
| Ver Inicio y Personas | ✅ | ✅ | ❌ |
| Registrar personas | ✅ | Solo jugadores | ❌ |
| Activar / desactivar personas | ✅ | ❌ | ❌ |
| Gestionar usuarios | ✅ | ❌ | ❌ |
| Ver equipos y campeonatos | ✅ | ✅ | ❌ |
| Crear / editar equipos | Cualquiera | Solo el suyo | ❌ |
| Activar / desactivar equipos | ✅ | ❌ | ❌ |
| Inscribir / anular inscripción | Cualquier equipo | Solo su equipo | ❌ |
| Crear / editar / eliminar campeonatos | ✅ | Solo consulta | ❌ |
| Ver su perfil, cambiar foto y contraseña | ✅ | ✅ | ✅ |

La navegación cambia según el rol:

- **ADMIN:** Inicio · Personas · Equipos · Usuarios · Perfil
- **DELEGADO:** Inicio · Personas · Equipos · Perfil
- **JUGADOR:** solo *Mi perfil* (sin barra inferior)

*Campeonatos* se abre desde el botón de la pantalla *Inicio*.

---

## 🗄️ Modelo de datos

Base de datos `club.db` (SQLite, `DB_VERSION = 4`).

```mermaid
erDiagram
    PERSONA ||--o| USUARIO : "tiene acceso"
    PERSONA ||--o| EQUIPO : "es delegado de"
    EQUIPO  ||--o{ INSCRIPCION_EQUIPO : "se inscribe"
    CAMPEONATO ||--o{ INSCRIPCION_EQUIPO : "compone"
    USUARIO ||--o{ INSCRIPCION_EQUIPO : "registra"

    PERSONA {
        int id PK
        text dni UK
        text nombre
        text apellidos
        text fecha_nacimiento
        int activo
        int es_jugador
        int es_delegado
        text posicion
        text telefono UK
        text correo UK
        int consentimiento_adulto
    }
    USUARIO {
        int id PK
        text email UK
        text password_hash
        text password_salt
        text rol
        int activo
        int debe_cambiar_clave
        int persona_id FK
    }
    EQUIPO {
        int id_equipo PK
        text dni_delegado FK
        text nombre UK
        text logotipo_url
        text estado
    }
    CAMPEONATO {
        int id_campeonato PK
        text denominacion
        text temporada
        int anio
        text fecha_inicio
        text fecha_fin
        int puntos_victoria
        int puntos_empate
        text estado
    }
    INSCRIPCION_EQUIPO {
        int id_campeonato PK
        int id_equipo PK
        text fecha_inscripcion
        int registrado_por FK
    }
```

Decisiones de diseño destacadas:

- **Restricciones en la base** (`CHECK`, `UNIQUE`, claves foráneas activadas), no solo en la interfaz.
- `usuario.persona_id` es `UNIQUE` y admite `NULL`: el administrador es una *cuenta técnica* sin persona.
- `inscripcion_equipo` usa clave primaria compuesta, por lo que un equipo no se inscribe dos veces en el mismo campeonato.
- El campeonato **compone** sus inscripciones: al eliminarlo se borran en cascada (`ON DELETE CASCADE`). No se puede eliminar un equipo con inscripciones (`RESTRICT`).
- Estados: equipo `ACTIVO / INACTIVO`; campeonato `PROGRAMADO / EN_CURSO / FINALIZADO`. Solo equipos activos se inscriben, y solo en campeonatos programados.
- Las fechas se guardan como texto ISO `yyyy-MM-dd`, que se ordena y compara correctamente en SQLite.

---

## 🔐 Seguridad

- Las contraseñas **nunca se guardan en texto plano**: se almacenan como hash **PBKDF2-HMAC-SHA256** (60 000 iteraciones) con una **sal aleatoria de 16 bytes** por usuario; la comparación se hace en tiempo constante.
- Todas las consultas usan **parámetros `?`** (sin concatenar texto del usuario) para evitar inyección SQL.
- El mensaje de error del login es el mismo si el correo no existe o la contraseña es incorrecta, para no revelar qué correos están registrados.
- Las consultas a la base corren en **hilos de fondo** (`AppExecutors`) para no congelar la pantalla.
- Ocultar un botón no sustituye la autorización: las reglas por rol también se comprueban al guardar. En una app con servidor, los permisos deben validarse en el servidor.

---

## 🛠️ Tecnologías y versiones

| Componente | Versión |
|---|---|
| Lenguaje | Java (compatibilidad 11) |
| Android Gradle Plugin | 8.5.2 |
| Gradle (wrapper) | 8.7 |
| compileSdk / targetSdk / minSdk | 34 / 34 / 26 |
| UI | Material Components 1.12.0, ViewBinding |
| Navegación | Navigation Component 2.7.7 (una Activity + Fragments) |
| Persistencia | SQLite (`SQLiteOpenHelper`, patrón DAO) |

El proyecto es 100 % Java: no usa Kotlin.

---

## 🚀 Cómo ejecutarlo

**Requisitos**

- Android Studio **Koala (2024.1.1) o más reciente**
- JDK 17 o superior (el que incluye Android Studio sirve)
- SDK Platform **34** y Build-Tools **34.0.0**
- Emulador o dispositivo con Android 8.0 (API 26) o superior

**Pasos**

```bash
git clone https://github.com/<tu-usuario>/<tu-repositorio>.git
```

1. En Android Studio: **File → Open** y elige la carpeta que contiene `settings.gradle.kts` (no la carpeta `app`).
2. Espera a que termine el *Gradle Sync*.
3. Pulsa **Run ▶** con un emulador o dispositivo conectado.

> Si cambias el esquema de la base de datos, desinstala la app del emulador (o sube `DB_VERSION` en `DbContract.java`) para que se vuelva a crear.

---

## 🔑 Usuarios de prueba

Se crean automáticamente la primera vez que se abre la app (datos de ejemplo para desarrollo y evaluación):

| Correo | Contraseña | Rol |
|---|---|---|
| `admin@club.pe` | `Admin123` | ADMIN (pide cambiar la contraseña al primer ingreso) |
| `delegado@club.pe` | `Delegado123` | DELEGADO |
| `jugador@club.pe` | `Jugador123` | JUGADOR |

> ⚠️ Son credenciales de demostración. Para una versión real, desactiva los datos de ejemplo con `CARGAR_DATOS_DE_PRUEBA = false` en `DbHelper.java` y cambia la contraseña del administrador.

---

## 📁 Estructura del proyecto

```
ClubDeportivo/
├── build.gradle.kts            # versión del plugin de Android
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/             # Gradle 8.7
└── app/src/main/
    ├── java/com/club/deportivo/
    │   ├── data/               # DbContract, DbHelper, PersonaDao, UsuarioDao,
    │   │                       # EquipoDao, CampeonatoDao, InscripcionDao
    │   ├── model/              # Persona, Usuario, Equipo, Campeonato, Inscripcion, enums…
    │   ├── util/               # PasswordUtils, SessionManager, AppExecutors, FotoUtils, Fechas
    │   └── ui/
    │       ├── login/          # LoginActivity, CambiarClaveActivity
    │       ├── main/           # MainActivity (navegación por rol)
    │       ├── inicio/         # resumen
    │       ├── personas/       # lista, detalle y formulario
    │       ├── usuarios/       # lista y formulario
    │       ├── equipos/        # lista, detalle y formulario
    │       ├── campeonatos/    # lista y formulario
    │       └── perfil/         # perfil y cambio de foto
    └── res/                    # layouts, menús, navegación, strings, drawables
```

---

## 🖼️ Capturas

> Agrega aquí tus capturas (guárdalas en una carpeta `docs/` del repositorio):
>
> | Login | Inicio (ADMIN) | Personas | Equipos |
> |---|---|---|---|
> | `docs/login.png` | `docs/inicio.png` | `docs/personas.png` | `docs/equipos.png` |

---

## 🧯 Solución de problemas

| Síntoma | Solución |
|---|---|
| `Cannot resolve symbol '...Binding'` | Verifica `viewBinding = true` en `app/build.gradle.kts`, luego **Sync Now** y **Build → Rebuild Project** |
| `android.useAndroidX is not enabled` | Debe existir `android.useAndroidX=true` en `gradle.properties` |
| Cambié una tabla y no se aplica | La base ya existía: desinstala la app del emulador y vuelve a ejecutarla |
| "Ocurrió un error. Inténtelo de nuevo." | Abre **Logcat**, filtra por `AppExecutors` y lee la excepción |
| La cámara no abre en el emulador | *Device Manager → editar emulador → Show Advanced Settings* y configura la cámara trasera como *Emulated* o *VirtualScene* |
| El emulador va lento | Usa una imagen x86_64 y asigna 2 GB de RAM o más |

---
