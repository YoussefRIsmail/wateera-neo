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
git commit -m "feat(v2.0.0): full clean-architecture rebuild with Room v3 (11 tables), Domain engines, Share Sheet, Trash, and 6-tab LifeHub"
git push origin main
Write-Host "Pushed v2.0.0 to YoussefRIsmail/wateera-neo! Open GitHub Actions to download your signed Release APK/AAB." -ForegroundColor Green
