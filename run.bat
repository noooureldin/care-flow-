@echo off
if not exist out (
    call build.bat
    if errorlevel 1 exit /b 1
)
java -cp out com.careflow.app.Main data
