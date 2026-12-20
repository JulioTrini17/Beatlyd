$ErrorActionPreference = 'Stop'
$repo = 'JulioTrini17/Beatlyd'
$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $repoRoot

$ghCommand = Get-Command gh.exe, gh -ErrorAction SilentlyContinue | Select-Object -First 1
$ghPath = if ($ghCommand) { $ghCommand.Source } else { $null }
if (-not $ghPath) {
    $ghCandidates = @(
        (Join-Path $env:ProgramFiles 'GitHub CLI\gh.exe'),
        (Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Links\gh.exe')
    )
    $ghPath = $ghCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
}
if (-not $ghPath) { throw 'No encuentro gh.exe. Reinicia VS Code o instala GitHub CLI para configurar los secretos.' }
& $ghPath auth status | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Inicia sesión con gh auth login y vuelve a ejecutar esta tarea.' }

$propertiesPath = Join-Path $repoRoot 'keystore.properties'
$keystorePath = Join-Path $repoRoot '.signing/beatlyd-release.p12'
if (-not (Test-Path -LiteralPath $propertiesPath) -or -not (Test-Path -LiteralPath $keystorePath)) {
    throw 'No se encontró la clave de lanzamiento local.'
}
$properties = Get-Content -LiteralPath $propertiesPath -Raw | ConvertFrom-StringData
$values = @{
    ANDROID_KEYSTORE_BASE64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystorePath))
    ANDROID_KEYSTORE_PASSWORD = $properties.storePassword
    ANDROID_KEY_ALIAS = $properties.keyAlias
    ANDROID_KEY_PASSWORD = $properties.keyPassword
}
if ($values.Values.Where({ [string]::IsNullOrWhiteSpace($_) }).Count -gt 0) { throw 'Faltan valores de firma en keystore.properties.' }

$confirmation = Read-Host "Escribe CONFIGURAR FIRMA $repo para guardar la clave en GitHub Actions Secrets"
if ($confirmation -cne "CONFIGURAR FIRMA $repo") { Write-Host 'Cancelado; no se cambió ningún secreto.'; exit 0 }

foreach ($name in $values.Keys) {
    $start = [Diagnostics.ProcessStartInfo]::new($ghPath, "secret set $name --repo $repo")
    $start.UseShellExecute = $false
    $start.RedirectStandardInput = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $process = [Diagnostics.Process]::new()
    $process.StartInfo = $start
    if (-not $process.Start()) { throw "No se pudo iniciar gh para $name." }
    $process.StandardInput.Write($values[$name])
    $process.StandardInput.Close()
    $stdout = $process.StandardOutput.ReadToEnd()
    $stderr = $process.StandardError.ReadToEnd()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw "No se pudo guardar $name en GitHub: $stderr $stdout" }
    Write-Host "Se guardó el secreto $name en $repo."
    $process.Dispose()
}
Write-Host 'Firma de GitHub Actions configurada. Mantén una copia de .signing/beatlyd-release.p12 fuera de este equipo.'
