param(
    [Parameter(Mandatory = $true)]
    [string]$Key
)

$reset = $false

# Delete from the Redis instance listening on 127.0.0.1:6379 (covers both host Redis and Docker port-forward)
try {
    $tcp = New-Object System.Net.Sockets.TcpClient("127.0.0.1", 6379)
    try {
        $stream = $tcp.GetStream()
        $keyBytes = [System.Text.Encoding]::UTF8.GetBytes($Key)
        $cmd = "*2`r`n`$3`r`nDEL`r`n`$$($keyBytes.Length)`r`n$Key`r`n"
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($cmd)
        $stream.Write($bytes, 0, $bytes.Length)
        $stream.Flush()
        $reader = New-Object System.IO.StreamReader($stream)
        $null = $reader.ReadLine()
        $reset = $true
    }
    finally {
        $tcp.Close()
    }
}
catch {
}

# Also delete inside the Docker redis:7 container if running
$container = docker ps --filter "ancestor=redis:7" --format "{{.Names}}" | Select-Object -First 1
if ($container) {
    docker exec $container redis-cli DEL $Key | Out-Null
    $reset = $true
}

if (-not $reset) {
    Write-Host "Redis not reachable on 127.0.0.1:6379 and no redis:7 container found. Run: docker compose up -d"
    exit 1
}

Write-Host "Reset key: $Key"