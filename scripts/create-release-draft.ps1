param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^v\d+\.\d+\.\d+$')]
    [string]$Tag
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $repoRoot

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Instala Git para preparar un release.' }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Instala GitHub CLI (gh) para preparar el borrador.' }
$gitRoot = git rev-parse --show-toplevel 2>$null
if ($LASTEXITCODE -ne 0 -or -not $gitRoot) { throw 'Esta carpeta aún no es un repositorio Git. Clona o inicializa el proyecto y configura origin primero.' }
$gradleFile = Get-Content (Join-Path $repoRoot 'app/build.gradle.kts') -Raw
$versionMatch = [regex]::Match($gradleFile, 'versionName\s*=\s*"([^"]+)"')
if (-not $versionMatch.Success) { throw 'No se encontró versionName en app/build.gradle.kts.' }
$version = $versionMatch.Groups[1].Value
if ($version -match '(?i)(alpha|beta|rc|snapshot)') { throw "La versión $version aún es preliminar; una publicación estable debe quitar ese sufijo." }
if ($Tag.TrimStart('v') -ne $version) { throw "La etiqueta $Tag no coincide con versionName $version." }
$status = git status --porcelain
if ($LASTEXITCODE -ne 0) { throw 'No se pudo leer el estado de Git.' }
if ($status) { throw 'Confirma primero todos los cambios. El borrador se crea únicamente desde un árbol Git limpio.' }
gh auth status | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Inicia sesión con gh auth login antes de crear el borrador.' }

$apk = Join-Path $repoRoot 'app/build/outputs/apk/release/app-release.apk'
& .\gradlew.bat :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación de la variante release.' }
if (-not (Test-Path -LiteralPath $apk)) { throw 'La compilación terminó sin generar app-release.apk.' }
$changelog = Get-Content (Join-Path $repoRoot 'CHANGELOG.md') -Raw
$sectionMatch = [regex]::Match($changelog, '(?ms)^## \[' + [regex]::Escape($version) + '\].*?(?=^## |\z)')
if (-not $sectionMatch.Success) { throw "Añade primero la sección [$version] a CHANGELOG.md." }
$notesFile = Join-Path ([System.IO.Path]::GetTempPath()) ("beatlyd-release-notes-{0}.md" -f [guid]::NewGuid())
Set-Content -LiteralPath $notesFile -Value $sectionMatch.Value.Trim() -Encoding utf8
try {
    $confirmation = Read-Host "Escribe CREAR BORRADOR $Tag para adjuntar el APK firmado localmente a un borrador de GitHub"
    if ($confirmation -cne "CREAR BORRADOR $Tag") { Write-Host 'Cancelado; no se creó ningún release.'; exit 0 }
    gh release create $Tag $apk --draft --title "Beatlyd $Tag · versión estable" --notes-file $notesFile --target HEAD
    if ($LASTEXITCODE -ne 0) { throw 'GitHub CLI no pudo crear el borrador.' }
    Write-Host "Borrador creado para revisión: $Tag"
} finally {
    Remove-Item -LiteralPath $notesFile -Force -ErrorAction SilentlyContinue
}
