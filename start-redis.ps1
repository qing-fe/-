# 一键启动 Redis 脚本 (PowerShell)
# 支持：自动查找 Redis 安装路径、检测是否已运行、后台启动

$ErrorActionPreference = "Stop"

# ==============================================
# 配置区（如果自动查找失败，请手动修改这里）
# ==============================================
$ManualRedisPath = "D:\Program-Files\Redis\redis-server.exe"  # 修改为你的路径
$RedisConfigPath = "D:\Program-Files\Redis\redis.windows.conf" # 配置文件路径（可选）
$Port = 6379

# ==============================================
# 颜色输出函数
# ==============================================
function Write-Info ($msg) { Write-Host "[INFO] $msg" -ForegroundColor Cyan }
function Write-Success ($msg) { Write-Host "[OK] $msg" -ForegroundColor Green }
function Write-Warn ($msg) { Write-Host "[WARN] $msg" -ForegroundColor Yellow }
function Write-Error ($msg) { Write-Host "[ERROR] $msg" -ForegroundColor Red }

# ==============================================
# 1. 检查端口是否已被占用（Redis 是否已运行）
# ==============================================
Write-Info "检查 Redis 是否已在运行..."
$tcpConnection = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue
if ($tcpConnection) {
    $process = Get-Process -Id $tcpConnection.OwningProcess -ErrorAction SilentlyContinue
    if ($process.ProcessName -match "redis") {
        Write-Success "Redis 已经在运行 (PID: $($process.Id), 端口: $Port)"
        Write-Info "按任意键打开 Redis CLI，或关闭窗口退出..."
        $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
        Start-Process redis-cli.exe -NoNewWindow
        return
    } else {
        Write-Warn "端口 $Port 被其他进程占用 ($($process.ProcessName), PID: $($process.Id))"
        exit 1
    }
}

# ==============================================
# 2. 自动查找 Redis 安装路径
# ==============================================
Write-Info "查找 Redis 安装路径..."

$redisServer = $null

# 2.1 先检查 PATH 中是否有 redis-server
$pathRedis = Get-Command redis-server.exe -ErrorAction SilentlyContinue
if ($pathRedis) {
    $redisServer = $pathRedis.Source
    Write-Info "从 PATH 找到: $redisServer"
}

# 2.2 尝试常见安装路径
$commonPaths = @(
    $ManualRedisPath,
    "D:\Program-Files\Redis\redis-server.exe",
    "D:\Redis\redis-server.exe",
    "C:\Program Files\Redis\redis-server.exe",
    "C:\Program Files (x86)\Redis\redis-server.exe",
    "C:\Redis\redis-server.exe"
)

foreach ($p in $commonPaths) {
    if (Test-Path $p) {
        $redisServer = $p
        Write-Info "从常见路径找到: $redisServer"
        break
    }
}

# 2.3 如果还找不到，全盘搜索（只在 D 盘和 C 盘根目录下一级搜索，避免太慢）
if (-not $redisServer) {
    Write-Warn "常见路径未找到，尝试快速搜索..."
    $searchPaths = @("D:\", "C:\")
    foreach ($root in $searchPaths) {
        if (Test-Path $root) {
            $found = Get-ChildItem -Path $root -Filter "redis-server.exe" -Recurse -ErrorAction SilentlyContinue -Depth 3 | Select-Object -First 1
            if ($found) {
                $redisServer = $found.FullName
                Write-Info "搜索找到: $redisServer"
                break
            }
        }
    }
}

if (-not $redisServer -or -not (Test-Path $redisServer)) {
    Write-Error "未找到 redis-server.exe，请修改脚本开头的 `$ManualRedisPath 为你的实际路径"
    Write-Host ""
    Write-Host "常见安装路径示例：" -ForegroundColor Yellow
    Write-Host "  D:\Program-Files\Redis\redis-server.exe"
    Write-Host "  D:\Redis\redis-server.exe"
    Write-Host "  C:\Program Files\Redis\redis-server.exe"
    exit 1
}

# ==============================================
# 3. 查找并验证配置文件
# ==============================================
$redisDir = Split-Path -Parent $redisServer
$configFile = $null

if ($RedisConfigPath -and (Test-Path $RedisConfigPath)) {
    $configFile = $RedisConfigPath
} else {
    # 尝试同目录下找配置文件
    $possibleConfigs = @(
        "$redisDir\redis.windows.conf",
        "$redisDir\redis.conf"
    )
    foreach ($cfg in $possibleConfigs) {
        if (Test-Path $cfg) {
            $configFile = $cfg
            break
        }
    }
}

# ==============================================
# 4. 启动 Redis
# ==============================================
Write-Info "准备启动 Redis..."
Write-Info "服务端: $redisServer"
if ($configFile) {
    Write-Info "配置文件: $configFile"
} else {
    Write-Warn "未找到配置文件，将使用默认配置启动"
}

# 构建启动参数
$startInfo = New-Object System.Diagnostics.ProcessStartInfo
$startInfo.FileName = $redisServer
if ($configFile) {
    $startInfo.Arguments = '"' + $configFile + '"'
}
$startInfo.WorkingDirectory = $redisDir
$startInfo.UseShellExecute = $false

# 启动进程
$process = [System.Diagnostics.Process]::Start($startInfo)

if ($process) {
    Start-Sleep -Seconds 1
    
    # 验证是否启动成功
    $verifyConnection = Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue
    if ($verifyConnection) {
        Write-Success "Redis 启动成功！"
        Write-Host ""
        Write-Host "=============================================" -ForegroundColor Green
        Write-Host "  Redis 运行中" -ForegroundColor Green
        Write-Host "  端口: $Port" -ForegroundColor Green
        Write-Host "  PID: $($process.Id)" -ForegroundColor Green
        Write-Host "  路径: $redisServer" -ForegroundColor Green
        Write-Host "=============================================" -ForegroundColor Green
        Write-Host ""
        Write-Host "常用命令：" -ForegroundColor Cyan
        Write-Host "  redis-cli ping        # 测试连接" -ForegroundColor Gray
        Write-Host "  redis-cli info        # 查看状态" -ForegroundColor Gray
        Write-Host "  redis-cli shutdown    # 关闭服务" -ForegroundColor Gray
        Write-Host ""
        Write-Info "按任意键退出此窗口（Redis 继续在后台运行）..."
        $null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
    } else {
        Write-Error "进程已创建但端口未监听，可能启动失败，请检查是否有报错信息"
    }
} else {
    Write-Error "启动失败"
}
