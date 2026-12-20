param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^v\d+\.\d+\.\d+$')]
    [string]$Tag
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $repoRoot

$gitRoot = git rev-parse --show-toplevel 2>$null
if ($LASTEXITCODE -ne 0 -or -not $gitRoot) { throw 'Esta carpeta aún no es un repositorio Git.' }
$gradleFile = Get-Content (Join-Path $repoRoot 'app/build.gradle.kts') -Raw
$versionMatch = [regex]::Match($gradleFile, 'versionName\s*=\s*"([^"]+)"')
if (-not $versionMatch.Success) { throw 'No se encontró versionName en app/build.gradle.kts.' }
$version = $versionMatch.Groups[1].Value
if ($version -match '(?i)(alpha|beta|rc|snapshot)') { throw "La versión $version aún es preliminar." }
if ($Tag.TrimStart('v') -ne $version) { throw "La etiqueta $Tag no coincide con versionName $version." }
if (-not (Test-Path -LiteralPath (Join-Path $repoRoot 'keystore.properties')) -or -not (Test-Path -LiteralPath (Join-Path $repoRoot '.signing/beatlyd-release.p12'))) {
    throw 'Falta la clave privada local. Revisa keystore.properties y .signing/beatlyd-release.p12.'
}
$status = git status --porcelain
if ($LASTEXITCODE -ne 0) { throw 'No se pudo leer el estado de Git.' }
if ($status) { throw 'Confirma primero todos los cambios; la etiqueta se crea desde un árbol limpio.' }
$remote = git remote get-url origin 2>$null
if ($LASTEXITCODE -ne 0 -or $remote -notmatch 'github\.com[:/]JulioTrini17/Beatlyd(?:\.git)?$') {
    throw "El remoto origin no apunta al repositorio Beatlyd: $remote"
}
if (git tag --list $Tag) { throw "La etiqueta $Tag ya existe localmente." }

& .\gradlew.bat --no-daemon --max-workers=2 :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación local del APK firmado.' }
$apk = Join-Path $repoRoot 'app/build/outputs/apk/release/app-release.apk'
if (-not (Test-Path -LiteralPath $apk)) { throw 'La compilación terminó sin generar app-release.apk.' }

$confirmation = Read-Host "Escribe SUBIR ETIQUETA $Tag para iniciar el workflow que prepara un borrador de release"
if ($confirmation -cne "SUBIR ETIQUETA $Tag") { Write-Host 'Cancelado; no se creó ni subió ninguna etiqueta.'; exit 0 }
git tag -a $Tag -m "Beatlyd $Tag · versión estable"
if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear la etiqueta local.' }
git push origin $Tag
if ($LASTEXITCODE -ne 0) { throw 'No se pudo subir la etiqueta. La etiqueta permanece local.' }
Write-Host "Etiqueta $Tag enviada. Cuando Actions termine, revisa el borrador en GitHub Releases."
