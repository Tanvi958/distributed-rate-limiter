
param(
    [string]$BaseUrl = "http://localhost:8081",
    [string]$EndpointPath = "/naive/user1",
    [int]$Requests = 50
)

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

try {
    $tasks = for ($i = 0; $i -lt $Requests; $i++) {
        [System.Threading.Tasks.Task]::Run([Action]{
            $startGate.Wait()

            try {
                $response = $client.GetAsync($uri).GetAwaiter().GetResult()
                return [int]$response.StatusCode
            }
            catch {
                Write-Warning $_.Exception.Message
                return 0
            }
        }.GetNewClosure())
    }

    # Release all requests simultaneously
    $startGate.Set()

    $results = [System.Threading.Tasks.Task]::WhenAll(
        [System.Threading.Tasks.Task[int]]@($tasks)
    ).GetAwaiter().GetResult()

    Write-Host "`nConcurrency Test Results"
    Write-Host "-----------------------"

    $results |
        Group-Object |
        ForEach-Object {
            Write-Host "$($_.Name): $($_.Count) requests"
        }
}
finally {
    $startGate.Dispose()
    $client.Dispose()
    $handler.Dispose()
}
