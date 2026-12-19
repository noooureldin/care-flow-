@echo off
setlocal EnableDelayedExpansion
rem Compiles the application into out\ (needs JDK 17 or newer).
if exist out rmdir /s /q out
mkdir out
(for /r src %%F in (*.java) do (
    set "source=%%F"
    echo "!source:\=/!"
)) > sources.txt
javac -d out @sources.txt
if errorlevel 1 goto build_failed
del sources.txt
xcopy /s /y /i src\com\careflow\gui\theme\fonts out\com\careflow\gui\theme\fonts >nul
xcopy /y src\com\careflow\messages.properties out\com\careflow\ >nul
echo Build finished: out\
exit /b 0

:build_failed
del sources.txt
rmdir /s /q out
exit /b 1
