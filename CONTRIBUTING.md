# Desarrollo y publicaciones

## Requisitos

- JDK 17
- Android SDK Platform 36 y Build Tools 36
- Git y GitHub CLI (`gh`) autenticado para crear/publicar releases

Compila con `./gradlew.bat :app:assembleDebug` o `./gradlew.bat :app:assembleRelease`.

## Preparar una actualización

1. Cambia `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Añade notas de versión al principio de `CHANGELOG.md`.
3. Actualiza el historial visible en Acerca de si corresponde.
4. Revisa y confirma los cambios en Git.
5. En VS Code ejecuta **Beatlyd: Crear borrador de release** y escribe la etiqueta estable (por ejemplo `v1.0.1`). El script compila el APK y crea un borrador privado con `app-release.apk` adjunto.
6. Revisa el borrador en GitHub. Cuando esté listo, ejecuta **Beatlyd: Publicar release aprobado**, escribe la misma etiqueta y confirma la publicación.

Las tareas no se ejecutan solas y no publican nada al abrir el proyecto. La publicación requiere invocar la tarea y confirmar la etiqueta.

## Firma de APK

Android solo permite actualizar una instalación si las versiones están firmadas con el mismo certificado. La configuración actual del proyecto usa la firma `debug` para compilar la variante `release`; conserva el mismo almacén de claves local entre versiones y no lo subas al repositorio. Para distribuir Beatlyd públicamente, configura una clave de lanzamiento privada, guárdala en un lugar seguro y usa siempre esa misma clave. Si se pierde o cambia, los usuarios no podrán instalar actualizaciones sobre la aplicación existente.

## Proceso GitHub

El borrador se crea desde el equipo de desarrollo con GitHub CLI para adjuntar el APK que acaba de compilarse localmente. Esto evita publicar un APK de CI firmado con una clave efímera. GitHub Actions compila la variante debug en cambios y pull requests como verificación; no crea ni publica releases.
