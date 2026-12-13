@echo off
chcp 65001 >nul
title 光年云图 - 开发环境
cd /d "%~dp0"

echo ============================================
echo   光年云图 LightyearCloud 开发环境启动
echo ============================================
echo.
echo 提示：请先确认 MySQL 已启动，且已导入
echo   sql\光年云图数据库初始化脚本.sql
echo   数据库连接参数可在 server\src\main\resources\application.yml 调整
echo   或用环境变量覆盖：MYSQL_HOST / MYSQL_PORT / MYSQL_DB / MYSQL_USER / MYSQL_PASSWORD
echo.

where java >nul 2>nul || (echo [错误] 未检测到 Java，请安装 JDK 17+ & pause & exit /b 1)
where mvn  >nul 2>nul || (echo [错误] 未检测到 Maven，请安装并配置 PATH & pause & exit /b 1)
where npm  >nul 2>nul || (echo [错误] 未检测到 Node.js / npm & pause & exit /b 1)

echo [1/2] 启动后端（Spring Boot，http://127.0.0.1:8080）...
start "lycimg-server" cmd /k "cd /d %~dp0server && mvn spring-boot:run"

echo [2/2] 启动前端开发服务器（Vite，http://127.0.0.1:5173）...
start "lycimg-web" cmd /k "cd /d %~dp0web && npm install && npm run dev"

echo.
echo 两个窗口已打开：后端 8080，前端 5173（前端已配置 /api 与 /files 代理到后端）。
echo 开发时访问 http://127.0.0.1:5173 即可，支持热更新。
echo.
pause