@echo off
rem ---- Starts the bank server (keep this window open) ----
cd /d "%~dp0"
set "JAVA_HOME=C:\JAVA\jdk-1.8"

"%JAVA_HOME%\bin\java.exe" -cp "out;lib\*" com.bank.server.BankServer
pause
