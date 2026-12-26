@echo off
setlocal EnableExtensions EnableDelayedExpansion

cd /d "%~dp0"

echo ================================================================
echo   Voter Registration Database - Build ^& Run (CMD)
echo ================================================================

REM 1. Locate JDK tools (prefer JAVA_HOME, then JDK 27 path, then PATH)
set "JAVAC_EXE=javac"
set "JAVA_EXE=java"
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_EXE=%JAVA_HOME%\bin\javac.exe"
        set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
    )
) else if exist "C:\Program Files\Java\jdk-27\bin\javac.exe" (
    set "JAVAC_EXE=C:\Program Files\Java\jdk-27\bin\javac.exe"
    set "JAVA_EXE=C:\Program Files\Java\jdk-27\bin\java.exe"
)

REM 2. Locate mysql-connector-j JAR (Maven local repo or lib folder)
set "MYSQL_JAR="
if exist "%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\9.1.0\mysql-connector-j-9.1.0.jar" (
    set "MYSQL_JAR=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\9.1.0\mysql-connector-j-9.1.0.jar"
) else if exist "%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar" (
    set "MYSQL_JAR=%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\8.3.0\mysql-connector-j-8.3.0.jar"
) else if exist "lib\mysql-connector-j-9.1.0.jar" (
    set "MYSQL_JAR=lib\mysql-connector-j-9.1.0.jar"
)

if not defined MYSQL_JAR (
    echo [ERROR] mysql-connector-j JAR not found in %USERPROFILE%\.m2 or lib\.
    echo Install Maven and run "mvn clean install", or place mysql-connector-j-9.1.0.jar in lib\.
    if /i not "%~1"=="--no-pause" pause
    exit /b 1
)

echo Using Driver: %MYSQL_JAR%

REM 3. Prepare output folders
if exist "build" rmdir /s /q "build"
mkdir "build\backend"
mkdir "build\frontend"

REM 4. Collect and compile backend sources (forward slashes avoid javac @argfile escaping issues)
(for /r "backend\src\main\java" %%F in (*.java) do (
    set "SRC=%%~fF"
    set "SRC=!SRC:\=/!"
    echo "!SRC!"
)) > "build\backend_sources.txt"

echo [1/3] Compiling backend...
"%JAVAC_EXE%" --release 17 -encoding UTF-8 -d "build\backend" @"build\backend_sources.txt"
if errorlevel 1 (
    echo [ERROR] Backend compilation failed.
    if /i not "%~1"=="--no-pause" pause
    exit /b 1
)
copy /y "backend\src\main\resources\db.properties" "build\backend\db.properties" >nul

REM 5. Collect and compile frontend sources
(for /r "frontend\src\main\java" %%F in (*.java) do (
    set "SRC=%%~fF"
    set "SRC=!SRC:\=/!"
    echo "!SRC!"
)) > "build\frontend_sources.txt"

echo [2/3] Compiling frontend...
"%JAVAC_EXE%" --release 17 -encoding UTF-8 -cp "build\backend" -d "build\frontend" @"build\frontend_sources.txt"
if errorlevel 1 (
    echo [ERROR] Frontend compilation failed.
    if /i not "%~1"=="--no-pause" pause
    exit /b 1
)

REM 6. Launch console menu application
echo [3/3] Starting Voter Registration Database Console...
echo.
"%JAVA_EXE%" -cp "build\frontend;build\backend;%MYSQL_JAR%" com.voterdb.ui.MainMenu
set "APP_EXIT=%ERRORLEVEL%"

echo.
echo Program exited with code %APP_EXIT%.
if /i not "%~1"=="--no-pause" pause
exit /b %APP_EXIT%
