# Valida schema.sql em banco Postgres vazio e na 2a execução (idempotência).
# Uso: .\scripts\validar-schema.ps1
# Requer container Docker do Postgres do projeto (padrão: projeto_26_02-db-1).

$ErrorActionPreference = 'Stop'
$container = if ($env:SCHEMA_SMOKE_CONTAINER) { $env:SCHEMA_SMOKE_CONTAINER } else { 'projeto_26_02-db-1' }
$user = if ($env:PGUSER) { $env:PGUSER } else { 'quadrante' }
$root = Split-Path -Parent $PSScriptRoot
$schema = Join-Path $root 'src\main\resources\db\schema.sql'
$db = 'schema_smoke'

if (-not (Test-Path $schema)) {
	throw "Arquivo não encontrado: $schema"
}

docker exec $container psql -U $user -d postgres -v ON_ERROR_STOP=1 -c "DROP DATABASE IF EXISTS $db;" -c "CREATE DATABASE $db;" | Out-Null
Get-Content $schema -Raw | docker exec -i $container psql -U $user -d $db -v ON_ERROR_STOP=1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Falha ao aplicar schema em banco vazio.' }
Get-Content $schema -Raw | docker exec -i $container psql -U $user -d $db -v ON_ERROR_STOP=1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Falha na reaplicação idempotente do schema.' }
docker exec $container psql -U $user -d postgres -c "DROP DATABASE IF EXISTS $db;" | Out-Null
Write-Host 'schema.sql OK (banco vazio + reexecução)'
