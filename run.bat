@echo off
REM TUS OOP2 – Parking Management System
REM Requires Java 21+ with --enable-preview for ScopedValue (Java 25 preview)

set SRC_DIR=src
set OUT_DIR=out
set MAIN_CLASS=tus.oop2.parking.Main

if not exist %OUT_DIR% mkdir %OUT_DIR%

echo [1/2] Compiling...
for /r %SRC_DIR% %%f in (*.java) do (
  echo %%f | findstr /v "tmp" >> sources.txt
)
javac --enable-preview --release 21 -d %OUT_DIR% -sourcepath %SRC_DIR% @sources.txt
del sources.txt

if errorlevel 1 (
  echo Compilation failed.
  exit /b 1
)

copy %SRC_DIR%\*.properties %OUT_DIR%\ >nul 2>&1

echo [2/2] Running...
java --enable-preview -cp %OUT_DIR% %MAIN_CLASS%
