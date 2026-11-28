param(
    [string]$DbUser = "root",
    [string]$DbPassword = ""
)

# SafetyLoop dev launcher (W1)
# Usage:
#   .\scripts\start-dev.ps1
#   .\scripts\start-dev.ps1 -DbPassword 1234
# Password is passed to the process via environment variables only.
# It is never written into application.yml or into any committed file.

if (-not $DbPassword) {
    $secure = Read-Host -AsSecureString ("MySQL password for '" + $DbUser + "'")
    $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}

if (-not $DbPassword) {
    Write-Host "No password given, aborting." -ForegroundColor Red
    exit 1
}

$env:DB_USERNAME = $DbUser
$env:DB_PASSWORD = $DbPassword

# This machine lost System32 from PATH after reboot, so we prepend the needed dirs.
$env:Path = "C:\Windows\System32;C:\Windows;D:\env\apache-maven-3.6.3\bin;C:\Program Files\Java\jdk-17\bin;" + $env:Path

Write-Host ("Starting backend with DB user '" + $DbUser + "' ...") -ForegroundColor Cyan
Write-Host "Health check: http://localhost:8080/api/health" -ForegroundColor DarkGray
Write-Host "Swagger UI : http://localhost:8080/swagger-ui/index.html" -ForegroundColor DarkGray

Push-Location -LiteralPath "E:\proj\safety-loop\backend"
try {
    mvn -B -DskipTests spring-boot:run
} finally {
    Pop-Location
}
