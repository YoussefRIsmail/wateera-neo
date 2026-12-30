$ErrorActionPreference = "Stop"

Write-Host "Running local secret guard before push..." -ForegroundColor Cyan
$forbidden = Get-ChildItem -Recurse -File | Where-Object {
    $_.Name -match '\.(jks|keystore|p12|pem)$' -or
    $_.Name -in @('keystore.properties', 'local.properties', 'google-services.json', '.env')
}
if ($forbidden) {
    Write-Host "BLOCKED! Remove secret files before pushing:" -ForegroundColor Red
    $forbidden | ForEach-Object { Write-Host " - $($_.FullName)" -ForegroundColor Yellow }
    exit 1
}

git status
git add .
git commit -m "feat(v1.1.0): full repo audit, LifeHub, Biometric lock, Hijri date, JSON backup, and 100% EN/AR parity"
git push origin main
Write-Host "Pushed to YoussefRIsmail/wateera-neo! Open GitHub Actions to download your new v1.1.0 APK/AAB." -ForegroundColor Green
