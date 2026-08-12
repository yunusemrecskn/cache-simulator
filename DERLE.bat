@echo off
REM ============================================================
REM  Projeyi derler ve target\CacheSimulator.jar dosyasini uretir.
REM  Jar kaybolduysa / kod degistiyse cift tiklayin.
REM ============================================================

cd /d "%~dp0"

set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.12"
set "MVN=C:\Users\hp\tools\apache-maven-3.9.16\bin\mvn.cmd"

if not exist "%MVN%" (
    echo.
    echo  HATA: Maven bulunamadi: %MVN%
    echo.
    pause
    exit /b 1
)

echo Derleniyor... (ilk seferde birkac dakika surebilir)
echo.
call "%MVN%" clean package

echo.
if exist "target\CacheSimulator.jar" (
    echo  BASARILI: target\CacheSimulator.jar hazir.
    echo  Simdi CALISTIR.bat dosyasina cift tiklayabilirsiniz.
) else (
    echo  HATA: jar uretilemedi. Yukaridaki mesajlara bakin.
)
echo.
pause
