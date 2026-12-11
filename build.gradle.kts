// Archivo de configuración del proyecto completo: aquí solo se declara la VERSIÓN del plugin de Android.
// El módulo :app lo aplica (sin versión) en app/build.gradle.kts.
//
// Compatibilidad (documentación oficial de Android):
//   AGP 8.5.x  ->  Gradle 8.7 (mínimo y por defecto), JDK 17 o superior, compileSdk máximo 34, Build Tools 34.0.0
// El proyecto está escrito solo en Java: no usa el plugin de Kotlin, por lo que no hay versión de Kotlin que alinear.
plugins {
    id("com.android.application") version "8.5.2" apply false
}
