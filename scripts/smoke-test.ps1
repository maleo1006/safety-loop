param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$UserName = "safety01",
    [string]$Pass = "123456"
)

# SafetyLoop W1 smoke test
# Usage: .\scripts\smoke-test.ps1
# Expects the backend to be running on $BaseUrl.

$script:passCount = 0
$script:failCount = 0

function Assert-Check {
    param([string]$Name, [bool]$Ok, [string]$Detail)
    if ($Ok) {
        $script:passCount++
        Write-Host ("[PASS] " + $Name + "   " + $Detail) -ForegroundColor Green
    } else {
        $script:failCount++
        Write-Host ("[FAIL] " + $Name + "   " + $Detail) -ForegroundColor Red
    }
}

Write-Host "=== SafetyLoop W1 smoke test ===" -ForegroundColor Cyan

# 1. health
try {
    $h = Invoke-RestMethod -Uri "$BaseUrl/api/health" -TimeoutSec 10
    Assert-Check "1. health" ($h.code -eq 0 -and $h.data.status -eq "UP") ("code=" + $h.code + " traceId=" + $h.traceId)
} catch {
    Assert-Check "1. health" $false ($_.Exception.Message)
    Write-Host "Server is not reachable. Start it first: .\scripts\start-dev.ps1" -ForegroundColor Yellow
    exit 1
}

# 2. wrong password must be rejected with 20001
try {
    $bad = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method Post -ContentType "application/json" `
        -Body (@{ username = $UserName; password = "definitely-wrong" } | ConvertTo-Json) -TimeoutSec 10
    Assert-Check "2. wrong password rejected" ($bad.code -eq 20001) ("code=" + $bad.code)
} catch {
    Assert-Check "2. wrong password rejected" $false ($_.Exception.Message)
}

# 3. correct password gets a token
$login = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method Post -ContentType "application/json" `
    -Body (@{ username = $UserName; password = $Pass } | ConvertTo-Json) -TimeoutSec 10
$token = $login.data.token
Assert-Check "3. login ok" ($login.code -eq 0 -and $null -ne $token -and $token.Length -gt 20) `
    ("user=" + $login.data.realName + " userId=" + $login.data.userId)

# 4. no token must be rejected with 20001
try {
    $noTok = Invoke-RestMethod -Uri "$BaseUrl/api/auth/me" -TimeoutSec 10
    Assert-Check "4. me without token rejected" ($noTok.code -eq 20001) ("code=" + $noTok.code)
} catch {
    Assert-Check "4. me without token rejected" $false ($_.Exception.Message)
}

# 5. with token, /me returns the project list and per-project roles
$headers = @{ Authorization = "Bearer $token" }
$me = Invoke-RestMethod -Uri "$BaseUrl/api/auth/me" -Headers $headers -TimeoutSec 10
$projCount = ($me.data.projects | Measure-Object).Count
Assert-Check "5. me returns projects" ($projCount -ge 1) ("projects=" + $projCount)
if ($projCount -ge 1) {
    $me.data.projects | ForEach-Object {
        Write-Host ("       - " + $_.projectId + "  " + $_.projectName + "  -> " + $_.roleCode + " (" + $_.roleName + ")") -ForegroundColor DarkGray
    }
}

# 6. logout must blacklist the token, reuse returns 20002
$null = Invoke-RestMethod -Uri "$BaseUrl/api/auth/logout" -Method Post -Headers $headers -TimeoutSec 10
try {
    $again = Invoke-RestMethod -Uri "$BaseUrl/api/auth/me" -Headers $headers -TimeoutSec 10
    Assert-Check "6. logout invalidates token" ($again.code -eq 20002) ("code=" + $again.code)
} catch {
    Assert-Check "6. logout invalidates token" $false ($_.Exception.Message)
}

Write-Host ""
Write-Host ("Result: PASS=" + $script:passCount + "   FAIL=" + $script:failCount) -ForegroundColor Cyan
if ($script:failCount -gt 0) { exit 1 }
