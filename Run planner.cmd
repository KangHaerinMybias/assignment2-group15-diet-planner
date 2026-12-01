@echo off
setlocal
cd /d "%~dp0"
if not exist "target\diet-plan-system-2.0.jar" goto build
if not exist "target\lib\derby-10.16.1.1.jar" goto build
if exist "target\lib\derbyshared-10.16.1.1.jar" goto launch
:build
call mvn -B package
if errorlevel 1 goto failed
:launch
java -jar "target\diet-plan-system-2.0.jar"
if not errorlevel 1 exit /b 0
:failed
echo Check that Java 17 or newer is available. Building from source also needs Maven.
pause
exit /b 1
