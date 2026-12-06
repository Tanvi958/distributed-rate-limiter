param(
    [Parameter(Mandatory = $true)]
    [string]$EndpointPath,
    [Parameter(Mandatory = $true)]
    [string]$Key,
    [int]$Runs = 3
)

for ($i = 1; $i -le $Runs; $i++) {
    Write-Host ""
    Write-Host "=== Run $i of $Runs ==="
    & "$PSScriptRoot\reset-key.ps1" -Key $Key
    & "$PSScriptRoot\concurrency-test.ps1" -EndpointPath $EndpointPath
}