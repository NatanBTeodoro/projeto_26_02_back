param(
  [Parameter(Mandatory = $true)]
  [string]$BaseUrl,
  [int]$IntervaloMinutos = 10
)

$health = "$($BaseUrl.TrimEnd('/'))/actuator/health"
Write-Host "Keep-alive a cada $IntervaloMinutos min -> $health"

while ($true) {
  try {
    $resposta = Invoke-WebRequest -Uri $health -Method GET -TimeoutSec 30
    Write-Host "$(Get-Date -Format 'HH:mm:ss') OK $($resposta.StatusCode)"
  } catch {
    Write-Host "$(Get-Date -Format 'HH:mm:ss') FALHA $($_.Exception.Message)"
  }
  Start-Sleep -Seconds ($IntervaloMinutos * 60)
}
