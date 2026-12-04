$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot ".env.local"

if (-not (Test-Path $envFile)) {
    Write-Error ".env.local not found at $envFile"
    exit 1
}

# Load .env.local into the current process environment without printing values
Get-Content $envFile | ForEach-Object {
    $rawLine = $_
    $trimmed = $rawLine.Trim()
    if ($trimmed -eq "" -or $trimmed.StartsWith("#")) {
        return
    }
    $idx = $rawLine.IndexOf("=")
    if ($idx -gt 0) {
        $key = $rawLine.Substring(0, $idx).Trim()
        $rawVal = $rawLine.Substring($idx + 1)
        $val = if ($key -eq "DB_PASSWORD") { $rawVal } else { $rawVal.Trim() }
        [Environment]::SetEnvironmentVariable($key, $val, "Process")
    }
}

if ([string]::IsNullOrWhiteSpace($env:DB_URL) -or
    [string]::IsNullOrWhiteSpace($env:DB_USER) -or
    [string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    Write-Error "DB_URL, DB_USER, and DB_PASSWORD must be set in .env.local before running the test."
    exit 1
}

# Ensure Maven and Java are available on PATH
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")

Write-Host "Running DatabaseConfigTest against Supabase Session Pooler..."
Push-Location (Join-Path $repoRoot "backend")
try {
    & mvn.cmd test -Dtest=DatabaseConfigTest
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
