param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$UserName = "safety01",
    [string]$Pass = "123456"
)

# SafetyLoop W1+ 冒烟测试（v1.2：业务错误带语义化 HTTP 状态码）
# 用法: .\scripts\smoke-test.ps1   （需后端已启动且数据库已导入 v1.2 data.sql）
# 兼容 PowerShell 5.1 / 7：非 2xx 也解析响应体

$script:passCount = 0
$script:failCount = 0

function Invoke-Api {
    param([string]$Method = "GET", [string]$Uri, [string]$Token, [string]$Body)
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    # PS 5.1 的坑：GET 带 -Body ""（空串）会报"无法发送具有此谓词类型的内容正文"，必须省略
    $invokeArgs = @{
        Uri = $Uri; Method = $Method; Headers = $headers
        ContentType = "application/json"; UseBasicParsing = $true; TimeoutSec = 15
    }
    if ($Body) { $invokeArgs.Body = $Body }
    try {
        $resp = Invoke-WebRequest @invokeArgs
        return @{ status = [int]$resp.StatusCode; json = ($resp.Content | ConvertFrom-Json) }
    } catch {
        # PS 5.1: ErrorDetails.Message 常为空，必须自己读响应流（先重置 Position）
        $content = $null
        try {
            $stream = $_.Exception.Response.GetResponseStream()
            $stream.Position = 0
            $reader = New-Object IO.StreamReader($stream, [Text.Encoding]::UTF8)
            $content = $reader.ReadToEnd()
        } catch {}
        if (-not $content) { $content = $_.ErrorDetails.Message }
        $json = $null
        if ($content) { try { $json = $content | ConvertFrom-Json } catch {} }
        $code = 0
        try { $code = [int]$_.Exception.Response.StatusCode } catch { $code = 0 }
        return @{ status = $code; json = $json }
    }
}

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

Write-Host "=== SafetyLoop smoke test (v1.2) ===" -ForegroundColor Cyan

# 1. health
$h = Invoke-Api -Uri "$BaseUrl/api/health"
Assert-Check "1. health" ($h.status -eq 200 -and $h.json.code -eq 0) ("http=" + $h.status)

# 2. wrong password: HTTP 401 + code 20001
$bad = Invoke-Api -Method POST -Uri "$BaseUrl/api/auth/login" -Body (@{ username = $UserName; password = "wrong" } | ConvertTo-Json)
Assert-Check "2. wrong password 401/20001" ($bad.status -eq 401 -and $bad.json.code -eq 20001) ("http=" + $bad.status + " code=" + $bad.json.code)

# 3. login ok
$login = Invoke-Api -Method POST -Uri "$BaseUrl/api/auth/login" -Body (@{ username = $UserName; password = $Pass } | ConvertTo-Json)
$token = $login.json.data.token
Assert-Check "3. login ok" ($login.status -eq 200 -and $token) ("user=" + $login.json.data.user.realName)

# 4. /me without token: HTTP 401
$noTok = Invoke-Api -Uri "$BaseUrl/api/auth/me"
Assert-Check "4. me without token 401" ($noTok.status -eq 401 -and $noTok.json.code -eq 20001) ("http=" + $noTok.status)

# 5. /me with token: projects + platformAdmin flag
$me = Invoke-Api -Uri "$BaseUrl/api/auth/me" -Token $token
$projCount = ($me.json.data.projects | Measure-Object).Count
Assert-Check "5. me returns projects" ($me.json.data.platformAdmin -eq $false -and $projCount -ge 1) ("projects=" + $projCount)

# 6. nonexistent project: HTTP 404 (P1-5: 404 优先于 403)
$nf = Invoke-Api -Uri "$BaseUrl/api/projects/99999" -Token $token
Assert-Check "6. nonexistent project 404/30001" ($nf.status -eq 404 -and $nf.json.code -eq 30001) ("http=" + $nf.status + " code=" + $nf.json.code)

# 7. non-admin calling admin api: HTTP 403
$forbidden = Invoke-Api -Uri "$BaseUrl/api/admin/users?pageNum=1&pageSize=5" -Token $token
Assert-Check "7. non-admin on /admin/users 403" ($forbidden.status -eq 403 -and $forbidden.json.code -eq 20003) ("http=" + $forbidden.status)

# 8. project detail
$detail = Invoke-Api -Uri "$BaseUrl/api/projects/2001" -Token $token
Assert-Check "8. project detail" ($detail.json.data.myRoleCode -eq "SAFETY") ("role=" + $detail.json.data.myRoleCode)

# 9. hazard list + actions filtering
$list = Invoke-Api -Uri "$BaseUrl/api/hazards?projectId=2001&pageNum=1&pageSize=10" -Token $token
Assert-Check "9. hazard list" ($list.json.code -eq 0 -and $list.json.data.total -ge 1) ("total=" + $list.json.data.total)

# 10. logout invalidates token: 401/20002
$null = Invoke-Api -Method POST -Uri "$BaseUrl/api/auth/logout" -Token $token
$again = Invoke-Api -Uri "$BaseUrl/api/auth/me" -Token $token
Assert-Check "10. logout invalidates token" ($again.status -eq 401 -and $again.json.code -eq 20002) ("http=" + $again.status + " code=" + $again.json.code)

Write-Host ""
Write-Host ("Result: PASS=" + $script:passCount + "   FAIL=" + $script:failCount) -ForegroundColor Cyan
if ($script:failCount -gt 0) { exit 1 }
