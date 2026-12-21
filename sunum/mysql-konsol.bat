@echo off
rem Sunumda kanit sorgularini calistirmak icin klinik_db'ye bagli MySQL konsolunu acar.
rem Sifre proje klasorundeki db.properties dosyasindan okunur.
chcp 65001 >nul
cd /d "%~dp0.."
for /f "usebackq tokens=1,* delims==" %%a in ("db.properties") do if "%%a"=="db.sifre" set "MYSQL_PWD=%%b"
title Klinik DB - MySQL Konsolu
echo Klinik veritabanina baglaniliyor... (cikmak icin: exit)
echo.
"%USERPROFILE%\mysql\mysql-8.4.9-winx64\bin\mysql.exe" -u root --default-character-set=utf8mb4 --table klinik_db
