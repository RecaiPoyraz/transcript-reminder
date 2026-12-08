@echo off
setlocal
set VERSION=8.10.2
set BASE=%~dp0
set HOME_DIR=%BASE%.gradle-dist\gradle-%VERSION%
if exist "%HOME_DIR%\bin\gradle.bat" goto run
if not exist "%BASE%.gradle-dist" mkdir "%BASE%.gradle-dist"
set ZIP=%BASE%.gradle-dist\gradle-%VERSION%-bin.zip
set URL=https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -UseBasicParsing '%URL%' -OutFile '%ZIP%'; Expand-Archive -Force '%ZIP%' '%BASE%.gradle-dist'"
if errorlevel 1 exit /b 1
:run
call "%HOME_DIR%\bin\gradle.bat" %*
