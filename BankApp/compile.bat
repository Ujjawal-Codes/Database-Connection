@echo off
rem ---- Compiles the whole project into the "out" folder ----
cd /d "%~dp0"
set "JAVA_HOME=C:\JAVA\jdk-1.8"

if not exist out mkdir out
"%JAVA_HOME%\bin\javac.exe" -encoding UTF-8 -sourcepath src -d out src\com\bank\server\BankServer.java src\com\bank\client\BankClient.java

if errorlevel 1 (
    echo.
    echo *** COMPILE FAILED - read the errors above ***
) else (
    echo.
    echo Compile OK
)
pause
