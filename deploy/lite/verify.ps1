#requires -Version 7.0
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
$old = @{}
$cleanupFailed = $false
Push-Location "$PSScriptRoot/../.."
try {
    foreach ($key in $settings.Keys) {
        $old[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, $settings[$key])
    }
    docker @composeArgs up -d --wait --wait-timeout 120
    if ($LASTEXITCODE) { throw 'Lite startup failed. Check Docker and the four host ports.' }
    $wrapper = if ($IsWindows) { 'joker-music-server/mvnw.cmd' } else { 'sh' }
    $arguments = if ($IsWindows) { @() } else { @('joker-music-server/mvnw') }
    & $wrapper @arguments -B '-Dtest=*Test,*Tests,LiteBaselineIT' verify
    if ($LASTEXITCODE) { throw 'Lite verification failed.' }
} finally {
    docker @composeArgs down --volumes
    $cleanupFailed = $LASTEXITCODE -ne 0
    foreach ($key in $old.Keys) { [Environment]::SetEnvironmentVariable($key, $old[$key]) }
    Pop-Location
}
if ($cleanupFailed) { throw "Check remaining resources for $project" }
