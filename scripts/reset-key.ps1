param(
    [Parameter(Mandatory = $true)]
    [string]$Key
)

function Send-RedisCommand {
    param(
        [System.IO.Stream]$Stream,
        [string[]]$CommandArgs
    )
    $sb = [System.Text.StringBuilder]::new()
    [void]$sb.Append("*$($CommandArgs.Count)`r`n")
    foreach ($arg in $CommandArgs) {
        $argBytes = [System.Text.Encoding]::UTF8.GetBytes($arg)
        [void]$sb.Append("`$$($argBytes.Length)`r`n$arg`r`n")
    }
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($sb.ToString())
    $Stream.Write($bytes, 0, $bytes.Length)
    $Stream.Flush()
}

$reset = $false

# Delete matching keys from Redis listening on 127.0.0.1:6379 (covers host Redis and Docker port-forward)
try {
    $tcp = New-Object System.Net.Sockets.TcpClient("127.0.0.1", 6379)
    $tcp.ReceiveTimeout = 5000
    try {
        $stream = $tcp.GetStream()
        $reader = New-Object System.IO.StreamReader($stream, [System.Text.Encoding]::UTF8)

        $cursor = "0"
        $matched = New-Object System.Collections.Generic.List[string]
        do {
            Send-RedisCommand -Stream $stream -CommandArgs @("SCAN", $cursor, "MATCH", $Key, "COUNT", "1000")
            $outer = $reader.ReadLine() # *2
            if (-not $outer -or -not $outer.StartsWith("*")) { throw "Unexpected SCAN response: $outer" }

            $null = $reader.ReadLine()  # $<len>
            $cursor = $reader.ReadLine()

            $arrHeader = $reader.ReadLine() # *<n>
            $count = [int]$arrHeader.Substring(1)
            for ($i = 0; $i -lt $count; $i++) {
                $lenLine = $reader.ReadLine()
                $len = [int]$lenLine.Substring(1)
                if ($len -ge 0) {
                    $k = $reader.ReadLine()
                    if ($k) { [void]$matched.Add($k) }
                }
            }
        } while ($cursor -ne "0")

        foreach ($k in ($matched | Select-Object -Unique)) {
            Send-RedisCommand -Stream $stream -CommandArgs @("DEL", $k)
            $null = $reader.ReadLine()
        }
        $reset = $true
    }
    finally {
        $tcp.Close()
    }
}
catch {
}

# Also delete matching keys inside the Docker redis:7 container if Docker is running
try {
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    $container = docker ps --filter "ancestor=redis:7" --format "{{.Names}}" 2>$null | Select-Object -First 1
    if ($LASTEXITCODE -eq 0 -and $container) {
        $keys = docker exec $container redis-cli --scan --pattern $Key 2>$null
        foreach ($k in $keys) {
            if ($k) { docker exec $container redis-cli DEL $k 2>$null | Out-Null }
        }
        $reset = $true
    }
    $ErrorActionPreference = $prevPref
}
catch {
}

if (-not $reset) {
    Write-Host "Redis container not found. Run: docker compose up -d"
    exit 1
}

Write-Host "Reset keys matching: $Key"
