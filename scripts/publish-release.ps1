param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^v\d+\.\d+\.\d+$')]
    [string]$Tag
)

$ErrorActionPreference = 'Stop'
$ghCommand = Get-Command gh.exe, gh -ErrorAction SilentlyContinue | Select-Object -First 1
$ghPath = if ($ghCommand) { $ghCommand.Source } else { $null }
if (-not $ghPath) {
    $ghCandidates = @(
        (Join-Path $env:ProgramFiles 'GitHub CLI\gh.exe'),
        (Join-Path $env:LOCALAPPDATA 'Microsoft\WinGet\Links\gh.exe')
    )
    $ghPath = $ghCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
}
if (-not $ghPath) { throw 'No encuentro gh.exe. Reinicia VS Code o instala GitHub CLI.' }
& $ghPath auth status | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Inicia sesión con gh auth login antes de publicar.' }
$isDraft = & $ghPath release view $Tag --json isDraft --jq .isDraft
if ($LASTEXITCODE -ne 0) { throw "No existe el release $Tag. Crea y revisa primero su borrador." }
if ($isDraft.Trim() -ne 'true') { throw "$Tag ya no está en borrador." }
$confirmation = Read-Host "Escribe PUBLICAR $Tag para hacer visible el APK en GitHub"
if ($confirmation -cne "PUBLICAR $Tag") { Write-Host 'Cancelado; el release sigue como borrador.'; exit 0 }
& $ghPath release edit $Tag --draft=false
if ($LASTEXITCODE -ne 0) { throw 'GitHub CLI no pudo publicar el release.' }
Write-Host "Release publicado: $Tag"
