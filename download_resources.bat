@echo off
chcp 65001 >nul

echo ===============================================
echo         下载静态资源脚本
echo ===============================================
echo.

:: 创建资源目录
mkdir -p src\main\resources\static\vendor\bootstrap\css
mkdir -p src\main\resources\static\vendor\bootstrap\js
mkdir -p src\main\resources\static\vendor\jquery
mkdir -p src\main\resources\static\vendor\font-awesome\css

echo 正在创建资源目录...

:: 下载Bootstrap CSS
echo 正在下载Bootstrap CSS...
powershell -Command "Invoke-WebRequest -Uri 'https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' -OutFile 'src\main\resources\static\vendor\bootstrap\css\bootstrap.min.css'"

:: 下载Bootstrap JS
echo 正在下载Bootstrap JS...
powershell -Command "Invoke-WebRequest -Uri 'https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js' -OutFile 'src\main\resources\static\vendor\bootstrap\js\bootstrap.bundle.min.js'"

:: 下载jQuery
echo 正在下载jQuery...
powershell -Command "Invoke-WebRequest -Uri 'https://cdn.jsdelivr.net/npm/jquery@3.6.4/dist/jquery.min.js' -OutFile 'src\main\resources\static\vendor\jquery\jquery.min.js'"

:: 下载Font Awesome
echo 正在下载Font Awesome...
powershell -Command "Invoke-WebRequest -Uri 'https://cdn.jsdelivr.net/npm/font-awesome@4.7.0/css/font-awesome.min.css' -OutFile 'src\main\resources\static\vendor\font-awesome\css\font-awesome.min.css'"

echo.
echo ===============================================
echo 静态资源下载完成！
echo ===============================================
echo.
pause