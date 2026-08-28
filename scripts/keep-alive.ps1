# Mantém a API do Render ativa chamando /api/saude periodicamente.
# Uso: .\scripts\keep-alive.ps1
#      .\scripts\keep-alive.ps1 -IntervaloMinutos 10 -Url "https://sua-api.onrender.com/api/saude"

param(
    [string]$Url = "https://urbamove-api.onrender.com/api/saude",
    [int]$IntervaloMinutos = 10
)

Write-Host "Keep-alive UrbaMove — $Url a cada $IntervaloMinutos min (Ctrl+C para parar)" -ForegroundColor Cyan

while ($true) {
    $hora = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    try {
        $resposta = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 120
        Write-Host "[$hora] OK $($resposta.StatusCode)" -ForegroundColor Green
    }
    catch {
        Write-Host "[$hora] ERRO $($_.Exception.Message)" -ForegroundColor Red
    }
    Start-Sleep -Seconds ($IntervaloMinutos * 60)
}
