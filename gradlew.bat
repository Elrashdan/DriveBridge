@echo off
setlocal
set GRADLE_VERSION=9.6.0
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set BASE_DIR=%GRADLE_USER_HOME%\drivebridge-wrapper
set DIST_DIR=%BASE_DIR%\gradle-%GRADLE_VERSION%
if exist "%DIST_DIR%\bin\gradle.bat" goto runGradle
where gradle >nul 2>nul
if %ERRORLEVEL%==0 goto installedGradle
if not exist "%BASE_DIR%" mkdir "%BASE_DIR%"
set ZIP=%BASE_DIR%\gradle-%GRADLE_VERSION%-bin.zip
if not exist "%ZIP%" powershell -NoProfile -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%ZIP%'"
powershell -NoProfile -Command "Expand-Archive -Force '%ZIP%' '%BASE_DIR%'"
:runGradle
call "%DIST_DIR%\bin\gradle.bat" %*
goto end
:installedGradle
gradle %*
:end
endlocal
