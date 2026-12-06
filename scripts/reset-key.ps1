param(
    [Parameter(Mandatory = $true)]
    [string]$Key
)

$container = docker ps --filter "ancestor=redis:7" --format "{{.Names}}" | Select-Object -First 1
if (-not $container) {
    Write-Host "Redis container not found. Run: docker compose up -d"
    exit 1
}
docker exec $container redis-cli DEL $Key | Out-Null
Write-Host "Reset key: $Key"