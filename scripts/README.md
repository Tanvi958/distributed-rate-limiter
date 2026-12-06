# Scripts

PowerShell helpers for load testing (tested on Windows PowerShell 5.1).
Start Redis first: `docker compose up -d`. Start the service on port 8081.

| Script | Purpose |
|---|---|
| `concurrency-test.ps1` | Fires 50 simultaneous requests at one endpoint and prints the count per HTTP status |
| `reset-key.ps1` | Deletes one Redis key so a test starts from zero |
| `run-test.ps1` | Resets the key, runs the concurrency test, repeats (default 3 runs) |

## Examples

```powershell
.\scripts\run-test.ps1 -EndpointPath "/naive/user1" -Key "naive:user1"
.\scripts\run-test.ps1 -EndpointPath "/fixed-lua/user1" -Key "fixed:user1"
.\scripts\run-test.ps1 -EndpointPath "/token-bucket/user1" -Key "bucket:user1"
```

If PowerShell blocks scripts, run once in that window:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```