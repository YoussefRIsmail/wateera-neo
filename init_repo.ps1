param(
    [Parameter(Mandatory = $true)]
    [string]$RemoteUrl
)

$ErrorActionPreference = "Stop"

Write-Host "Checking for accidental secret files..." -ForegroundColor Cyan
$forbidden = Get-ChildItem -Recurse -File | Where-Object {
    $_.Name -match '\.(jks|keystore|p12|pem)$' -or
    $_.Name -in @('keystore.properties', 'local.properties', 'google-services.json', '.env')
}

if ($forbidden) {
    Write-Host "BLOCKED! Remove these secret files from the project folder before committing:" -ForegroundColor Red
    $forbidden | ForEach-Object { Write-Host " - $($_.FullName)" -ForegroundColor Yellow }
    exit 1
}

if (-not (Test-Path ".git")) {
    git init
    git branch -M main
}

git add .
git commit -m "chore: initial Wateera Android native release-ready repository"

if (git remote | Select-String -Pattern "^origin$") {
    git remote set-url origin $RemoteUrl
} else {
    git remote add origin $RemoteUrl
}

git push -u origin main
Write-Host "Done! Now open GitHub -> Actions to watch your Release build." -ForegroundColor Green
