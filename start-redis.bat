@echo off
chcp 65001 >nul
title 一键启动 Redis
echo =============================================
echo   Redis 一键启动工具
echo =============================================
echo.

:: 检查 PowerShell 是否可用
powershell -Command "Get-Host" >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] 未找到 PowerShell，无法运行启动脚本
    pause
    exit /b 1
)

:: 以非管理员权限运行即可（Redis 不需要管理员）
echo 正在启动 Redis...
powershell -ExecutionPolicy Bypass -File "%~dp0start-redis.ps1"

if %errorlevel% neq 0 (
    echo.
    echo [ERROR] 启动过程出现异常
    pause
)
