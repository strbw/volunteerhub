param(
    [string]$BackupDir = "$PSScriptRoot\backups"
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir | Out-Null
}

$dbHost = if ($env:DB_HOST) { $env:DB_HOST } else { "localhost" }
$dbPort = if ($env:DB_PORT) { $env:DB_PORT } else { "3306" }
$dbName = if ($env:DB_NAME) { $env:DB_NAME } else { "volunteerhub" }
$dbUser = if ($env:DB_USER) { $env:DB_USER } else { "root" }
$dbPass = if ($env:DB_PASSWORD) { $env:DB_PASSWORD } else { "" }
$useSsl = ($env:DB_USE_SSL -eq "true")

$mysqldump = Get-Command mysqldump -ErrorAction SilentlyContinue
if (-not $mysqldump) {
    throw "Khong tim thay lenh 'mysqldump' trong PATH. Hay cai MySQL Client hoac chay backup tu Docker container."
}

$ts = (Get-Date).ToUniversalTime().ToString("yyyyMMdd-HHmmss")
$outFile = Join-Path $BackupDir "volunteerhub-$ts.sql"

$argsList = @(
    "-h", $dbHost,
    "-P", $dbPort,
    "-u", $dbUser,
    "--single-transaction",
    "--set-gtid-purged=OFF",
    "--default-character-set=utf8mb4"
)
if ($useSsl) {
    $argsList += "--ssl-mode=REQUIRED"
}
$argsList += $dbName

$prevPwd = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = $dbPass
    & $mysqldump.Source @argsList | Out-File -FilePath $outFile -Encoding utf8
} finally {
    $env:MYSQL_PWD = $prevPwd
}

Write-Host "Backup completed: $outFile"
