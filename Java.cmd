@echo off
cd /d "%~dp0"
chcp 65001 >nul
if exist "%USERPROFILE%\.jdks\ms-11.0.30\bin\javac.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\ms-11.0.30"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if not exist build mkdir build
javac -encoding UTF-8 -d build java\*.java
if not errorlevel 1 java.exe -Dfile.encoding=UTF-8 -cp "build;lib/*" Main
if errorlevel 1 pause

