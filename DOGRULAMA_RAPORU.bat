@echo off
REM ============================================================
REM  Konsol dogrulama raporu - tum senaryolari calistirir
REM  Java 17+ bir surumu kendisi arayip bulur.
REM ============================================================

setlocal enabledelayedexpansion
cd /d "%~dp0"
chcp 65001 > nul

if not exist "target\CacheSimulator.jar" (
    echo.
    echo  HATA: target\CacheSimulator.jar bulunamadi.
    echo  Once DERLE.bat dosyasina cift tiklayin.
    echo.
    pause
    exit /b 1
)

call :FIND_JAVA
if not defined JAVA_BIN (
    echo.
    echo  HATA: Java 17 veya uzeri bir surum bulunamadi.
    echo  https://adoptium.net adresinden JDK 21 kurun.
    echo.
    pause
    exit /b 1
)

"!JAVA_BIN!\java.exe" -Dstdout.encoding=UTF-8 -jar "target\CacheSimulator.jar" --cli

echo.
pause
exit /b 0


REM ------------------------------------------------------------
:FIND_JAVA
set "JAVA_BIN="
set "BEST=0"

if defined JAVA_HOME call :TRY_DIR "%JAVA_HOME%\bin"

for /d %%D in ("C:\Program Files\Java\jdk-*")             do call :TRY_DIR "%%~D\bin"
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-*")  do call :TRY_DIR "%%~D\bin"
for /d %%D in ("C:\Program Files\Microsoft\jdk-*")         do call :TRY_DIR "%%~D\bin"
for /d %%D in ("C:\Program Files\Amazon Corretto\jdk*")    do call :TRY_DIR "%%~D\bin"
for /d %%D in ("C:\Program Files\Zulu\zulu-*")             do call :TRY_DIR "%%~D\bin"

for /f "delims=" %%P in ('where java 2^>nul') do call :TRY_DIR "%%~dpP."

if exist "%TEMP%\cachesim_ver.txt" del /q "%TEMP%\cachesim_ver.txt" >nul 2>&1
exit /b 0


REM ------------------------------------------------------------
REM  Surum okuma iki adima bolundu: once gecici dosyaya yaz, sonra
REM  oku. Yol icindeki bosluk/parantez ("Program Files (x86)")
REM  batch ayristiricisini bozmasin diye.
REM ------------------------------------------------------------
:TRY_DIR
set "CAND=%~1"
if not exist "%CAND%\java.exe" exit /b 0

"%CAND%\java.exe" -version > "%TEMP%\cachesim_ver.txt" 2>&1
if errorlevel 1 exit /b 0

set "VSTR="
for /f tokens^=2^ delims^=^" %%v in ('findstr /i "version" "%TEMP%\cachesim_ver.txt"') do (
    if not defined VSTR set "VSTR=%%v"
)
if not defined VSTR exit /b 0

for /f "delims=." %%m in ("!VSTR!") do set "VMAJ=%%m"
if not defined VMAJ exit /b 0

if !VMAJ! LSS 17 exit /b 0
if !VMAJ! LEQ !BEST! exit /b 0

set "BEST=!VMAJ!"
set "JAVA_BIN=%CAND%"
exit /b 0
