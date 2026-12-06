param(
    [string]$BaseUrl = "http://localhost:8081",
    [string]$EndpointPath = "/naive/user1",
    [int]$Requests = 50
)

Add-Type -AssemblyName System.Net.Http

$uri = "$($BaseUrl.TrimEnd('/'))/$($EndpointPath.TrimStart('/'))"

Write-Host "Starting concurrency test..."
Write-Host "Endpoint: $uri"
Write-Host "Requests: $Requests"

# Bypass the local HTTP proxy
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.UseProxy = $false

$client = [System.Net.Http.HttpClient]::new($handler)

# Hold all requests until they are ready to start together
$startGate = [System.Threading.ManualResetEventSlim]::new($false)
$pool = [runspacefactory]::CreateRunspacePool(1, [Math]::Max(1, $Requests))
$pool.Open()

$workerScript = {
    param($client, $startGate, $uri)

    $startGate.Wait()

    try {
        $response = $client.GetAsync($uri).GetAwaiter().GetResult()
        return [int]$response.StatusCode
    }
    catch {
        Write-Warning $_.Exception.Message
        return 0
    }
}

$jobs = @()

try {
    $jobs = for ($i = 0; $i -lt $Requests; $i++) {
        $ps = [powershell]::Create().
            AddScript($workerScript).
            AddArgument($client).
            AddArgument($startGate).
            AddArgument($uri)
        $ps.RunspacePool = $pool

        [PSCustomObject]@{
            PowerShell = $ps
            Handle     = $ps.BeginInvoke()
        }
    }

    # Release all requests simultaneously
    $startGate.Set()

    $results = foreach ($job in $jobs) {
        $job.PowerShell.EndInvoke($job.Handle)
    }

    Write-Host "`nConcurrency Test Results"
    Write-Host "-----------------------"

    $results |
        Group-Object |
        Sort-Object Name |
        ForEach-Object {
            Write-Host "$($_.Name): $($_.Count) requests"
        }
}
finally {
    foreach ($job in $jobs) {
        $job.PowerShell.Dispose()
    }
    $pool.Close()
    $pool.Dispose()
    $startGate.Dispose()
    $client.Dispose()
    $handler.Dispose()
}
