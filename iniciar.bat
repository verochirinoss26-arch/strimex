@echo off
chcp 65001 >nul
title Strimex
cd /d "%~dp0"

echo.
echo   Strimex - peliculas y series a tu medida
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo   No se encontro Java. Instala Java 17 o una version mas nueva.
  pause
  exit /b 1
)

sc query MySQL84 | find "RUNNING" >nul
if errorlevel 1 (
  echo   MySQL esta apagado, intentando encenderlo...
  net start MySQL84 >nul 2>nul
  if errorlevel 1 echo   No se pudo encender MySQL84: abre este archivo como administrador.
)

echo   Compilando...
set "SALIDA=%TEMP%\strimex-clases"
if exist "%SALIDA%" rmdir /s /q "%SALIDA%"
dir /s /b backend\src\*.java > "%TEMP%\strimex-fuentes.txt"
javac -encoding UTF-8 -d "%SALIDA%" -cp "backend\lib\mysql-connector-j-8.4.0.jar" @"%TEMP%\strimex-fuentes.txt"
if errorlevel 1 (
  echo   El codigo no compilo. Revisa los mensajes de arriba.
  pause
  exit /b 1
)

start "" /b cmd /c "timeout /t 3 /nobreak >nul & start "" http://localhost:8120"
java -Dstdout.encoding=UTF-8 -cp "%SALIDA%;backend\lib\mysql-connector-j-8.4.0.jar" strimex.Arranque
pause
