Start-Sleep 15
$ports = @(8080, 8081, 8082, 8083, 8084, 8085)
foreach ($port in $ports) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if ($conn) {
        Write-Host ("Port {0}: LISTENING" -f $port) -ForegroundColor Green
    } else {
        Write-Host ("Port {0}: NOT LISTENING" -f $port) -ForegroundColor Red
    }
}