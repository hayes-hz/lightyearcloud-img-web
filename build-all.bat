@echo off
chcp 65001 >nul
title 光年云图 - 构建部署包
cd /d "%~dp0"

echo ============================================
echo   光年云图 LightyearCloud 构建（前后端一体）
echo ============================================
echo.

where npm >nul 2>nul || (echo [错误] 未检测到 Node.js / npm & pause & exit /b 1)
where mvn >nul 2>nul || (echo [错误] 未检测到 Maven & pause & exit /b 1)

echo [1/2] 构建前端产物到 server\src\main\resources\static ...
cd /d "%~dp0web"
call npm install --no-fund --no-audit || (echo [错误] 前端依赖安装失败 & pause & exit /b 1)
call npm run build || (echo [错误] 前端构建失败 & pause & exit /b 1)

echo.
echo [2/2] 打包后端（含前端产物）...
cd /d "%~dp0server"
call mvn -DskipTests clean package || (echo [错误] 后端打包失败 & pause & exit /b 1)

echo.
echo ============================================
echo   构建完成：server\target\lycimg-server.jar
echo   运行：java -jar server\target\lycimg-server.jar
echo   访问：http://127.0.0.1:8080
echo ============================================
echo.
pause