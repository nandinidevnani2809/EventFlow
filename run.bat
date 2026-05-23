@echo off
echo ========================================
echo Smart Event Approval Workflow System
echo ========================================
echo.

echo [1/3] Checking Maven...
where mvn >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Maven not found in PATH.
    echo Please install Maven from https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo [2/3] Compiling project...
cd /d "%~dp0"
mvn compile -q
if %errorlevel% neq 0 (
    echo ERROR: Compilation failed. See output above.
    pause
    exit /b 1
)
echo Compilation successful!

echo [3/3] Running application...
mvn javafx:run

pause
