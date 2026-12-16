#requires -Version 7.0
# Only use the temporary resources created by verify.ps1 -Gateway.
$ErrorActionPreference = 'Stop'
if ($env:LITE_GATEWAY_TEST -ne 'true' -or $env:MINIO_BUCKET -notmatch '^joker-check-[a-f0-9]{10}$') {
    throw 'Run deploy/lite/verify.ps1 -Gateway instead.'
}
$logs = New-Item -ItemType Directory -Force "target/$env:MINIO_BUCKET"
Write-Host "Gateway check logs: $logs"
$gatewayUrl = 'http://127.0.0.1:18088'
function Start-App($module, $port) {
    $jar = if ($module -eq "joker-music-server") {
        Get-Item "$module/target/music-gateway-check.jar"
    } else {
        Get-Item "$module/target/$module-*.jar"
    }
    $options = @{
        FilePath = 'java'
        ArgumentList = @('-jar', ('"' + $jar.FullName + '"'), '--server.address=127.0.0.1', "--server.port=$port",
            '--spring.cloud.nacos.discovery.server-addr=127.0.0.1:18848',
            "--spring.cloud.nacos.discovery.group=$env:MINIO_BUCKET",
            '--spring.cloud.nacos.discovery.ip=127.0.0.1',
            '--spring.cloud.nacos.discovery.enabled=true')
        RedirectStandardOutput = "$logs/$port.log"
        RedirectStandardError = "$logs/$port.err"
        PassThru = $true
    }
    if ($IsWindows) { $options.WindowStyle = 'Hidden' }
    Start-Process @options
}
function Wait-Ready($process, $url) {
    for ($i=0; $i -lt 60; $i++) {
        if ($process.HasExited) { throw "Process exited before $url was ready. See $logs" }
        try {
            $result = Invoke-RestMethod $url -TimeoutSec 2
            if ($result.status -eq 'UP' -or $result.data.songId -eq 1) { return }
        } catch { }
        Start-Sleep 1
    }
    throw "Timed out: $url. See $logs"
}
function Check-Api($base) {
    $user = Invoke-RestMethod "$base/user/login" -Method Post -ContentType application/json `
        -Body '{"email":"user@example.test","password":"DemoOnly42"}'
    $admin = Invoke-RestMethod "$base/admin/login" -Method Post -ContentType application/json `
        -Body '{"username":"liteadmin","password":"DemoOnly42"}'
    if (!$user.data -or !$admin.data) { throw "Login failed: $base" }
    $lyrics = Invoke-RestMethod "$base/song/getLyrics/1" -Headers @{Authorization=$user.data}
    if ($lyrics.code -ne 0 -or $lyrics.data -ne '[00:00.00]Lite Silence') { throw "Lyrics mismatch: $base" }
    $upload = Invoke-RestMethod "$base/admin/updateSongAudio/1" -Method Patch `
        -Headers @{Authorization="Bearer $($admin.data)"} -Form @{audio=$audio; duration='1.04'}
    if ($upload.code -ne 0) { throw "Upload failed: $base" }
    $search = Invoke-RestMethod "$base/song/getAllSongs" -Method Post -ContentType application/json `
        -Body '{"pageNum":1,"pageSize":12,"songName":"Silence"}' -ResponseHeadersVariable headers
    if ($search.code -ne 0 -or $search.data.total -ne 1 -or $search.data.items[0].songId -ne 1) {
        throw "Search mismatch: $base"
    }
    $trace = [guid]::Parse(($headers['X-Trace-Id'] -join ',')).ToString()
    Write-Host "Login, lyrics, upload, search OK: $base traceId=$trace"
    return $trace
}
$music = $gateway = $null
try {
    $frames = [byte[]]::new(417 * 40)
    for ($i=0; $i -lt $frames.Length; $i+=417) {
        $frames[$i]=255; $frames[$i+1]=251; $frames[$i+2]=144
    }
    [IO.File]::WriteAllBytes("$logs/silence.mp3", $frames)
    $audio = Get-Item "$logs/silence.mp3"
    $music = Start-App joker-music-server 18080
    $gateway = Start-App joker-gateway 18088
    Wait-Ready $music 'http://127.0.0.1:18080/actuator/health'
    Wait-Ready $gateway "$gatewayUrl/actuator/health"
    Wait-Ready $gateway "$gatewayUrl/song/getSongDetail/1"
    Check-Api 'http://127.0.0.1:18080'
    $trace = Check-Api $gatewayUrl
    foreach ($port in 18080,18088) {
        if (!(Select-String -Path "$logs/$port.log" -SimpleMatch "traceId=$trace" -Quiet)) {
            throw "Missing trace in $port.log"
        }
    }
    $origin = 'http://localhost:8089'
    $preflight = Invoke-WebRequest "$gatewayUrl/song/getAllSongs" -Method Options -Headers @{
        Origin=$origin; 'Access-Control-Request-Method'='POST'; 'Access-Control-Request-Headers'='content-type'
    }
    if ($preflight.Headers['Access-Control-Allow-Origin'] -notcontains $origin) { throw 'CORS failed' }
    Stop-Process -InputObject $music
    $music.WaitForExit()
    $music = Start-App joker-music-server 18081
    Wait-Ready $music 'http://127.0.0.1:18081/actuator/health'
    Wait-Ready $gateway "$gatewayUrl/song/getSongDetail/1"
    Check-Api $gatewayUrl
    Write-Host 'Gateway discovered new port without restart.'
} finally {
    foreach ($app in $gateway,$music) {
        if ($app -and !$app.HasExited) { Stop-Process -InputObject $app; $app.WaitForExit() }
    }
}
