@echo off
setlocal enabledelayedexpansion

set "APP_HOME=%~dp0"
if "%APP_HOME:~-1%"=="\" set "APP_HOME=%APP_HOME:~0,-1%"

set "WRAPPER_JAR=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar"
if exist "%WRAPPER_JAR%" (
    if defined JAVA_HOME (
        "%JAVA_HOME%\bin\java.exe" -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
    ) else (
        java.exe -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
    )
    exit /b %ERRORLEVEL%
)

set "GRADLE_VER=8.7"
set "DIST_URL=https://services.gradle.org/distributions/gradle-%GRADLE_VER%-bin.zip"
if defined GRADLE_USER_HOME (
    set "CACHE_DIR=%GRADLE_USER_HOME%\wrapper\dists\sightline-gradle-%GRADLE_VER%"
) else (
    set "CACHE_DIR=%USERPROFILE%\.gradle\wrapper\dists\sightline-gradle-%GRADLE_VER%"
)
set "GRADLE_BIN=%CACHE_DIR%\gradle-%GRADLE_VER%\bin\gradle.bat"

if not exist "%GRADLE_BIN%" (
    if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"
    set "TMP_ZIP=%CACHE_DIR%\gradle-%GRADLE_VER%-bin.zip"
    echo Downloading Gradle %GRADLE_VER%...
    powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%TMP_ZIP%'"
    if errorlevel 1 exit /b 1
    echo Extracting Gradle %GRADLE_VER%...
    powershell -NoProfile -Command "Expand-Archive -Path '%TMP_ZIP%' -DestinationPath '%CACHE_DIR%' -Force"
    if errorlevel 1 exit /b 1
    del /q "%TMP_ZIP%" 2>nul
)

call "%GRADLE_BIN%" %*
exit /b %ERRORLEVEL%
