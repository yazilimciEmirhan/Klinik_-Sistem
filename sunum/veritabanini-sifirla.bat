@echo off
rem Sunumdan once veritabanini ilk haline (ornek verilerle) dondurur.
chcp 65001 >nul
cd /d "%~dp0.."
for /f "usebackq tokens=1,* delims==" %%a in ("db.properties") do if "%%a"=="db.sifre" set "MYSQL_PWD=%%b"
"%USERPROFILE%\mysql\mysql-8.4.9-winx64\bin\mysql.exe" -u root --default-character-set=utf8mb4 < sql\klinik_db.sql
if errorlevel 1 (
    echo HATA: Veritabani sifirlanamadi. MySQL calisiyor mu? ^(mysql-baslat.bat^)
) else (
    echo Veritabani ilk haline donduruldu.
)
pause
