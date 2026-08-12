@echo off
REM ============================================================
REM  Gelismis Cache Simulatoru - Calistirma Kisayolu
REM  Cift tiklayarak calistirin.
REM
REM  Sistemde birden fazla Java kurulu olabilir ve varsayilan
REM  olan eski olabilir (JDK 11 gibi). Bu betik kurulu Java
REM  surumlerini tarar ve 17+ olanlarin EN YUKSEGINI secer.
REM ============================================================

setlocal enabledelayedexpansion
cd /d "%~dp0"

if not exist "target\CacheSimulator.jar" (
    echo.
    echo  HATA: target\CacheSimulator.jar bulunamadi.
    echo.
    echo  Once DERLE.bat dosyasina cift tiklayin.
    echo.
    pause
    exit /b 1
)

call :FIND_JAVA

if not defined JAVA_BIN (
    echo.
    echo  HATA: Java 17 veya uzeri bir surum bulunamadi.
    echo.
    echo  Bu program Java 17 ile derlendi ve calismak icin
    echo  Java 17+ gerekiyor.
    echo.
    echo  Cozum: https://adoptium.net adresinden JDK 21 kurun.
    echo.
    pause
    exit /b 1
)

echo Cache Simulatoru baslatiliyor...
echo Kullanilan Java: Java !BEST!  ^(!JAVA_BIN!^)
start "" "!JAVA_BIN!\javaw.exe" -jar "target\CacheSimulator.jar"
exit /b 0


REM ------------------------------------------------------------
REM  Kurulu Java'lari tarar, 17+ olanlarin en yuksegini secer.
REM  Cikti: JAVA_BIN = bin klasoru, BEST = major surum numarasi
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

REM PATH uzerindeki java'lar da aday olsun
for /f "delims=" %%P in ('where java 2^>nul') do call :TRY_DIR "%%~dpP."

if exist "%TEMP%\cachesim_ver.txt" del /q "%TEMP%\cachesim_ver.txt" >nul 2>&1
exit /b 0


REM ------------------------------------------------------------
REM  Bir aday bin klasorunu degerlendirir.
REM  Surum okumayi iki adima boluyoruz: once java -version ciktisini
REM  gecici dosyaya yaz, sonra oradan oku. Boylece yol icindeki
REM  bosluk ve parantezler ( "Program Files (x86)" gibi ) batch
REM  ayristiricisini bozmuyor.
REM ------------------------------------------------------------
:TRY_DIR
set "CAND=%~1"
if not exist "%CAND%\javaw.exe" exit /b 0
if not exist "%CAND%\java.exe"  exit /b 0

"%CAND%\java.exe" -version > "%TEMP%\cachesim_ver.txt" 2>&1
if errorlevel 1 exit /b 0

set "VSTR="
for /f tokens^=2^ delims^=^" %%v in ('findstr /i "version" "%TEMP%\cachesim_ver.txt"') do (
    if not defined VSTR set "VSTR=%%v"
)
if not defined VSTR exit /b 0

for /f "delims=." %%m in ("!VSTR!") do set "VMAJ=%%m"
if not defined VMAJ exit /b 0

REM Java 8 ve oncesi "1.8.0_xx" biciminde -> major 1 cikar, elenir
if !VMAJ! LSS 17 exit /b 0
if !VMAJ! LEQ !BEST! exit /b 0

set "BEST=!VMAJ!"
set "JAVA_BIN=%CAND%"
exit /b 0
