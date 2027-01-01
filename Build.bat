@echo off
setlocal
cd /d "%~dp0"

if exist "build" rmdir /S /Q "build"
mkdir "build\classes"

javac -encoding UTF-8 --release 8 -d "build\classes" "src\app\Launcher.java"
if errorlevel 1 (
  echo LAUNCHER COMPILE FAILED.
  exit /b 1
)

javac -encoding UTF-8 --release 25 --add-modules jdk.attach,jdk.httpserver -d "build\classes" ^
  "src\painting\PaintingHook.java" ^
  "src\painting\PaintingColorCheck.java" ^
  "src\painting\PaintingOverlay.java" ^
  "src\painting\PaintingPan.java" ^
  "src\blacksmithing\BlacksmithHook.java" ^
  "src\blacksmithing\BlacksmithOverlay.java" ^
  "src\blacksmithing\BlacksmithQuad.java" ^
  "src\blacksmithing\AnvilInspectHook.java" ^
  "src\misc\MenuInspectHook.java" ^
  "src\misc\MenuInspectExtents.java" ^
  "src\fishing\FishingHudHook.java" ^
  "src\mapper\Mapper.java" ^
  "src\core\CoreEngine.java" ^
  "src\core\QoLCore.java" ^
  "src\core\QoLAgent.java" ^
  "src\ui\SaoUi.java" ^
  "src\app\Main.java"
if errorlevel 1 (
  echo COMPILE FAILED.
  exit /b 1
)

(
  echo Manifest-Version: 1.0
  echo Main-Class: app.Launcher
  echo Agent-Class: core.QoLAgent
  echo Can-Retransform-Classes: true
  echo Can-Redefine-Classes: true
  echo.
) > "build\MANIFEST.MF"

jar cfm "build\SAO-QoL-Tool.jar" "build\MANIFEST.MF" -C "build\classes" .
if errorlevel 1 (
  echo JAR FAILED.
  exit /b 1
)

copy /Y "build\SAO-QoL-Tool.jar" "SAO-QoL-Tool.jar" >nul
if errorlevel 1 (
  echo JAR COPY FAILED - close SAO-QoL-Tool.jar and retry.
  exit /b 1
)

echo Built %cd%\SAO-QoL-Tool.jar successfully.
endlocal
