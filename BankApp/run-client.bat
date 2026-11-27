@echo off
rem ---- Starts a bank client (start the server first) ----
cd /d "%~dp0"
set "JAVA_HOME=C:\JAVA\jdk-1.8"

"%JAVA_HOME%\bin\java.exe" -cp "out" com.bank.client.BankClient
pause
