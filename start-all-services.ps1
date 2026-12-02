# Kill existing Java processes for these services
Get-Process java -ErrorAction SilentlyContinue | Where-Object { 
    $_.MainWindowTitle -like "*shopora*" -or $_.MainWindowTitle -like "*spring-boot*" -or $_.Path -like "*shopora*"
} | Stop-Process -Force

# Also kill by port usage
$ports = @(8080, 8081, 8082, 8083, 8084, 8085)
foreach ($port in $ports) {
    $process = Get-NetTCPConnection -LocalPort $port -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty OwningProcess
    if ($process) {
        Stop-Process -Id $process -Force -ErrorAction SilentlyContinue
    }
}

Start-Sleep 2

$mvnw = "C:\Users\Rajpu\Desktop\ASC\shopora-backend\user-service\mvnw.cmd"
$baseDir = "C:\Users\Rajpu\Desktop\ASC\shopora-backend"

$services = @(
    @{ Name = "api-gateway"; Port = 8080; Dir = "$baseDir\api-gateway" },
    @{ Name = "product-catalog-service"; Port = 8081; Dir = "$baseDir\product-catalog-service" },
    @{ Name = "user-service"; Port = 8082; Dir = "$baseDir\user-service" },
    @{ Name = "order-service"; Port = 8083; Dir = "$baseDir\order-service" },
    @{ Name = "card-validation-service"; Port = 8084; Dir = "$baseDir\card-validation-service" },
    @{ Name = "payment-service"; Port = 8085; Dir = "$baseDir\payment-service" }
)

foreach ($svc in $services) {
    Write-Host "Starting $($svc.Name) on port $($svc.Port)..." -ForegroundColor Green
    Start-Process -FilePath "cmd.exe" -ArgumentList "/c", "cd /d $($svc.Dir) && $mvnw spring-boot:run -DskipTests" -WindowStyle Normal
    Start-Sleep 3
}

Write-Host "All services started!" -ForegroundColor Cyan