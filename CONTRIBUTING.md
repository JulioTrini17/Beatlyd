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
5. En VS Code ejecuta **Beatlyd: Crear borrador de release** y escribe la etiqueta estable (por ejemplo `v1.0.1`). El script compila, crea y sube una etiqueta Git aprobada; GitHub Actions compila el APK firmado y crea un borrador privado.
6. Revisa el borrador en GitHub. Cuando esté listo, ejecuta **Beatlyd: Publicar release aprobado**, escribe la misma etiqueta y confirma la publicación.

Las tareas no se ejecutan solas y no publican nada al abrir el proyecto. La publicación requiere invocar la tarea y confirmar la etiqueta.

## Firma de APK

Android solo permite actualizar una instalación si las versiones están firmadas con el mismo certificado. El almacén privado local se guarda en `.signing/beatlyd-release.p12` y sus credenciales en `keystore.properties`; ambos están ignorados por Git. Conserva una copia segura fuera de este equipo. Si se pierde o cambia, los usuarios no podrán instalar actualizaciones sobre la aplicación existente.

Para que GitHub Actions firme los APK, instala e inicia sesión en GitHub CLI (`gh auth login`) y ejecuta una vez la tarea **Beatlyd: Configurar firma de GitHub Actions**. Esta guarda el almacén y sus credenciales como secretos del repo sin mostrarlos en la terminal. No publiques el almacén ni los valores de contraseña.

## Proceso GitHub

La verificación de rama compila debug. Al subir una etiqueta `vX.Y.Z` aprobada desde VS Code, el workflow `android-release.yml` compila el APK con la clave privada de Actions, crea un GitHub Release en borrador y adjunta `app-release.apk`. Revisa el borrador antes de publicarlo con la tarea **Beatlyd: Publicar release aprobado**.
