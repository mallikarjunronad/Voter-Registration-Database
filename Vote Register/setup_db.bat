@echo off
setlocal EnableExtensions

echo ================================================================
echo   Voter Registration Database - MySQL Setup (voter_db)
echo ================================================================

set "MYSQL_EXE=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
if not exist "%MYSQL_EXE%" (
    where mysql >nul 2>&1
    if errorlevel 1 (
        echo [ERROR] mysql.exe not found. Install MySQL 8 or add its bin folder to PATH.
        pause
        exit /b 1
    )
    set "MYSQL_EXE=mysql"
)

set "DB_USER=root"
if not "%~1"=="" set "DB_USER=%~1"

echo.
echo [1/2] Importing schema.sql into MySQL (user: %DB_USER%)...
echo Enter your MySQL password when prompted.
"%MYSQL_EXE%" -u %DB_USER% -p < "%~dp0schema.sql"
if errorlevel 1 (
    echo [ERROR] Failed to import schema.sql. Make sure MySQL 8 service is running and password is correct.
    pause
    exit /b 1
)

echo.
echo [2/2] Importing sample_data.sql (3 constituencies, 5 booths, 10 voters)...
echo Enter your MySQL password again when prompted.
"%MYSQL_EXE%" -u %DB_USER% -p < "%~dp0sample_data.sql"
if errorlevel 1 (
    echo [ERROR] Failed to import sample_data.sql.
    pause
    exit /b 1
)

echo.
echo [OK] Database voter_db created and seeded successfully!
echo Next step: Update backend\src\main\resources\db.properties (if password is not 'root')
echo            and run run.bat
pause
