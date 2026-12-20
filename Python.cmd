@echo off
cd /d "%~dp0"
chcp 65001 >nul
set "PYTHONUTF8=1"
if exist "%LocalAppData%\Programs\Python\Python313\python.exe" (
  "%LocalAppData%\Programs\Python\Python313\python.exe" python\main.py
) else (
  py -3 python\main.py
)
if errorlevel 1 pause

