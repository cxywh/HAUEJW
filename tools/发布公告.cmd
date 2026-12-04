@echo off
chcp 65001 >nul
setlocal
set "PS=%SystemRoot%\System32\WindowsPowerShell\v1.0\powershell.exe"
"%PS%" -NoProfile -ExecutionPolicy Bypass -File "%~dp0notice.ps1" %*
if errorlevel 1 (
    echo.
    echo [出错了，把上面的提示发给我]
    pause
)
endlocal
