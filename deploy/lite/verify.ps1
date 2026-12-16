#requires -Version 7.0
param([switch]$Gateway)
$ErrorActionPreference = 'Stop'
$project = 'joker-check-' + [guid]::NewGuid().ToString('N').Substring(0,10)
$composeArgs = @('compose','-p',$project,'-f',"$PSScriptRoot/compose.yaml")
$settings = @{
    MYSQL_USERNAME = 'joker_lite'
    MYSQL_PASSWORD = [guid]::NewGuid().ToString('N')
    MYSQL_URL = 'jdbc:mysql://127.0.0.1:13306/joker_lite?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC'
    REDIS_DATABASE = '1'
    REDIS_HOST = '127.0.0.1'
    REDIS_PORT = '16379'
    REDIS_PASSWORD = ''
    MINIO_ENDPOINT = 'http://127.0.0.1:19000'
    MINIO_ACCESS_KEY = 'jokerlite'
    MINIO_SECRET_KEY = [guid]::NewGuid().ToString('N')
    MINIO_BUCKET = $project
    JWT_SECRET = [guid]::NewGuid().ToString('N')
    SPRING_CONFIG_IMPORT = 'optional:classpath:lite-only.properties'
}
$settings.NACOS_ENABLED = 'false'
$settings.LITE_GATEWAY_TEST = $Gateway.IsPresent.ToString().ToLowerInvariant()
if ($Gateway) {
    $composeArgs += @('-f', "$PSScriptRoot/../gateway/compose.yaml")
    $settings.LITE_MYSQL_PORT = '23306'
    $settings.LITE_REDIS_PORT = '26379'
    $settings.LITE_MINIO_PORT = '29000'
    $settings.LITE_CONSOLE_PORT = '29001'
    $settings.MYSQL_URL = $settings.MYSQL_URL.Replace(':13306', ':23306')
    $settings.REDIS_PORT = $settings.LITE_REDIS_PORT
    $settings.MINIO_ENDPOINT = 'http://127.0.0.1:29000'
}
$old = @{}
$cleanupFailed = $false
Push-Location "$PSScriptRoot/../.."
try {
    foreach ($key in $settings.Keys) {
        $old[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, $settings[$key])
    }
    docker @composeArgs up -d --wait --wait-timeout 120
    if ($LASTEXITCODE) { throw 'Lite startup failed. Check Docker and the configured host ports.' }
    $wrapper = if ($IsWindows) { 'joker-music-server/mvnw.cmd' } else { 'sh' }
    $arguments = @()
    if (!$IsWindows) { $arguments += 'joker-music-server/mvnw' }
    if ($Gateway) { $arguments += '-Dmusic.jar.name=music-gateway-check' }
    & $wrapper @arguments -B '-Dtest=*Test,*Tests,LiteBaselineIT' verify
    if ($LASTEXITCODE) { throw 'Lite verification failed.' }
    if ($Gateway) { & "$PSScriptRoot/../gateway/check.ps1" }
} finally {
    docker @composeArgs down --volumes
    $cleanupFailed = $LASTEXITCODE -ne 0
    foreach ($key in $old.Keys) { [Environment]::SetEnvironmentVariable($key, $old[$key]) }
    Pop-Location
}
if ($cleanupFailed) { throw "Check remaining resources for $project" }
