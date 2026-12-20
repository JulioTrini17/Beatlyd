<div align="center">

# Beatlyd

### Tu música, a tu manera.

Reproductor de música local para Android, creado con Kotlin, Jetpack Compose y Material 3.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![License: GPL v3](https://img.shields.io/badge/Licencia-GPL--3.0-blue)](LICENSE)
[![Versión](https://img.shields.io/badge/versi%C3%B3n-1.0.0%20estable-9B59B6)](CHANGELOG.md)

<br>

[Descargar para Android](https://github.com/JulioTrini17/Beatlyd/releases/latest) · [Ver novedades](CHANGELOG.md) · [Reportar un problema](https://github.com/JulioTrini17/Beatlyd/issues)

</div>

---

## Una biblioteca hecha para ti

Beatlyd reúne tu música local en una experiencia personalizable: organiza álbumes y artistas, edita etiquetas, sigue letras sincronizadas y escucha con controles diseñados para acompañar cada carátula.

### 🎨 Interfaz y reproductores

- Temas Material You con colores dinámicos derivados de la portada.
- Varios estilos de reproductor, incluidos diseños inspirados en Spotify, Apple Music, YouTube Music y estilos editoriales.
- Carátulas animadas, fondos difuminados configurables y controles adaptables.
- Mini reproductor, widgets de inicio y tarjetas para compartir.

### 🎵 Escucha

- Reproducción local con Media3, cola, reproducción sin pausas y crossfade.
- Letras sincronizadas con seguimiento por palabra o por párrafo y opción de desenfoque.
- Ecualizador, ReplayGain, control de velocidad y temporizador de sueño.
- Chromecast y reproducción de archivos de audio abiertos desde otras aplicaciones.

### 🗂️ Biblioteca y etiquetas

- Explora canciones, álbumes, artistas, géneros y listas.
- Edita metadatos y carátulas, con guardado en la biblioteca y en los formatos de archivo compatibles.
- Busca información, portadas y letras en servicios en línea opcionales.
- Estadísticas locales, historial, favoritos, canciones fijadas y Wrapped anual.

## Galería

| Inicio y biblioteca | Reproductor Material You |
|:--:|:--:|
| ![Inicio personalizado](docs/images/home-personalized.png) | ![Reproductor Material You](docs/images/player-classic.png) |
| **Reproductor Aurora** | **Reproductor editorial cálido** |
| ![Reproductor Aurora](docs/images/player-aurora.png) | ![Estilo editorial cálido](docs/images/player-editorial-warm.png) |
| **Reproductor editorial oscuro** | **Letras sincronizadas** |
| ![Estilo editorial oscuro](docs/images/player-editorial-dark.png) | ![Visor de letras](docs/images/lyrics-viewer.png) |
| **Inicio y biblioteca** | **Wrapped** |
| ![Biblioteca Beatlyd](docs/images/home-library.png) | ![Historia Wrapped](docs/images/wrapped-story.png) |

<details>
<summary>Más capturas</summary>

<div align="center">

![Edición de metadatos](docs/images/metadata-editor.png)

![Reproductor Wrapped](docs/images/player-wrapped.png)

</div>
</details>

## Descargar e instalar

<div align="center">

### Beatlyd para Android · versión estable 1.0.0

[![Descargar APK para Android](https://img.shields.io/badge/Descargar-APK%20para%20Android-3975D5?style=for-the-badge&logo=android&logoColor=white)](https://github.com/JulioTrini17/Beatlyd/releases/latest)

</div>

Abre la página de [última versión](https://github.com/JulioTrini17/Beatlyd/releases/latest), descarga `app-release.apk` e instala el archivo. Android puede pedir que permitas la instalación desde la aplicación que usaste para descargarlo. Las futuras actualizaciones también se pueden consultar desde la campana dentro de Beatlyd; Android mostrará su confirmación de instalación.

## Compilar desde el código

Requisitos: JDK 17, Android SDK Platform 36 y el wrapper Gradle incluido.

```powershell
./gradlew.bat :app:assembleDebug
./gradlew.bat :app:assembleRelease
```

El APK se genera en `app/build/outputs/apk/<tipo>/`. Las publicaciones estables se preparan localmente desde VS Code como borradores de GitHub Release; revisa [CONTRIBUTING.md](CONTRIBUTING.md) y [CHANGELOG.md](CHANGELOG.md).

## Diseño

| Elemento | Guía visual |
|:--|:--|
| **Color** | Base carbón `#111418`, azul Beatlyd `#A9C7FF` y superficies Material You. Los reproductores pueden tomar tonos de la carátula. |
| **Tipografía** | Roboto y tipografía del sistema, con jerarquía clara para títulos, artistas y metadatos. |
| **Formas** | Superficies redondeadas, portadas cuadradas y hojas modales para acciones relacionadas. |
| **Movimiento** | Transiciones de pista, desplazamiento de títulos largos y animaciones vinculadas a la reproducción. |

## Tecnología

Kotlin · Jetpack Compose · Material 3 · AndroidX Media3 · Room · Paging · Coil · Glance · Chromecast.

## Privacidad

La biblioteca y las estadísticas de escucha se almacenan localmente. Las consultas en línea para metadatos, imágenes o letras requieren conexión y se realizan cuando se solicita esa función. Beatlyd no incluye un servicio de streaming.

## Colaborar

Consulta [CONTRIBUTING.md](CONTRIBUTING.md) para compilar el proyecto, registrar cambios y preparar un borrador de release. Las publicaciones no se hacen automáticamente: la tarea de VS Code pide una confirmación antes de crear el borrador y otra antes de publicarlo.

## Licencia y créditos

Beatlyd se distribuye bajo [GNU GPL v3](LICENSE). Las dependencias mantienen sus respectivas licencias.

<div align="center">

Hecho con ♫ y Kotlin por [Julio Trini17](https://github.com/JulioTrini17).

</div>
