param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^v\d+\.\d+\.\d+$')]
    [string]$Tag
)

$ErrorActionPreference = 'Stop'
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Instala GitHub CLI (gh) para publicar el release.' }
gh auth status | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Inicia sesión con gh auth login antes de publicar.' }
$isDraft = gh release view $Tag --json isDraft --jq .isDraft
if ($LASTEXITCODE -ne 0) { throw "No existe el release $Tag. Crea y revisa primero su borrador." }
if ($isDraft.Trim() -ne 'true') { throw "$Tag ya no está en borrador." }
$confirmation = Read-Host "Escribe PUBLICAR $Tag para hacer visible el APK en GitHub"
if ($confirmation -cne "PUBLICAR $Tag") { Write-Host 'Cancelado; el release sigue como borrador.'; exit 0 }
gh release edit $Tag --draft=false
if ($LASTEXITCODE -ne 0) { throw 'GitHub CLI no pudo publicar el release.' }
Write-Host "Release publicado: $Tag"
