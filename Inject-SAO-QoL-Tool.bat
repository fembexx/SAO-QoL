@echo off
setlocal
cd /d "%~dp0"

if not exist "%~dp0SAO-QoL-Tool.jar" (
  echo [SAO Quality of Life Tool] SAO-QoL-Tool.jar was not found next to this script.
  echo Please EXTRACT the entire ZIP folder first before running Inject-SAO-QoL-Tool.bat!
  powershell -NoProfile -Command "Add-Type -AssemblyName PresentationFramework; [System.Windows.MessageBox]::Show('Please extract the entire ZIP folder first before running SAO Quality of Life Tool!', 'SAO Quality of Life Tool', 'OK', 'Warning')" >nul 2>&1
  pause
  exit /b 1
)

start "" javaw -jar "%~dp0SAO-QoL-Tool.jar"
endlocal
