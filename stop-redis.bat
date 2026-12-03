@echo off
chcp 65001 >nul
title 一键停止 Redis
echo =============================================
echo   Redis 一键停止工具
echo =============================================
echo.

echo 正在查找 Redis 进程...

:: 尝试通过端口 6379 查找进程
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :6379 ^| findstr LISTENING') do (
    echo 找到 Redis 进程，PID: %%a
    echo 正在停止...
    taskkill /PID %%a /F >nul 2>&1
    if !errorlevel! equ 0 (
        echo [OK] Redis 已停止 (PID: %%a)
    ) else (
        echo [WARN] 无法停止进程，请手动检查
    )
    echo.
    pause
    exit /b 0
)

:: 如果没找到端口监听，尝试按进程名查找
tasklist | findstr redis-server >nul 2>&1
if %errorlevel% equ 0 (
    echo 通过进程名找到 redis-server，正在停止...
    taskkill /F /IM redis-server.exe >nul 2>&1
    echo [OK] Redis 已停止
) else (
    echo [INFO] 未找到运行中的 Redis 进程
)

echo.
pause
