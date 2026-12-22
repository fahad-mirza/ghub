@echo off
REM ============================================================================
REM  build_local.bat : FALLBACK build of ghub.jar and ghub_mock.jar on Windows,
REM  using the Java Development Kit that comes with Stata. NOT YET TESTED.
REM
REM  The normal route is java/build.sh (run in the Claude session and on GitHub
REM  Actions). Use this only if you want to rebuild the jars yourself.
REM  It needs no downloads: ghub 0.1.2 uses no outside library.
REM
REM  Usage:  build_local.bat "C:\Program Files\StataNow19"
REM  Output: build_local_out\ghub.jar, build_local_out\ghub_mock.jar and their
REM          SHA-256 fingerprints, to compare with SHA256SUMS.txt.
REM ============================================================================
setlocal enabledelayedexpansion
if "%~1"=="" (
  echo Give the Stata folder, for example: build_local.bat "C:\Program Files\StataNow19"
  exit /b 1
)
set "JBIN="
for /f "delims=" %%F in ('dir /b /s "%~1\utilities\java\javac.exe" 2^>nul') do set "JBIN=%%~dpF"
if "%JBIN%"=="" (
  echo javac.exe was not found under "%~1\utilities\java"
  exit /b 1
)
echo Using Java in %JBIN%
cd /d "%~dp0java"
if exist build_local rmdir /s /q build_local
mkdir build_local\main build_local\mock build_local\test
dir /b /s src\*.java > build_local\src.txt
dir /b /s mock\*.java > build_local\mock.txt
dir /b /s testsfi\*.java src\*.java mock\*.java test\*.java > build_local\test.txt
"%JBIN%javac.exe" -encoding UTF-8 --release 11 -d build_local\main @build_local\src.txt || exit /b 1
"%JBIN%javac.exe" -encoding UTF-8 --release 11 -d build_local\mock @build_local\mock.txt || exit /b 1
"%JBIN%javac.exe" -encoding UTF-8 --release 11 -nowarn -d build_local\test @build_local\test.txt || exit /b 1
"%JBIN%java.exe" -cp build_local\test ghub.SelfTest || exit /b 1
if not exist "%~dp0build_local_out" mkdir "%~dp0build_local_out"
pushd build_local\main
"%JBIN%jar.exe" --create --no-manifest --date=2026-01-01T00:00:00Z --file "%~dp0build_local_out\ghub.jar" ghub || exit /b 1
popd
pushd build_local\mock
"%JBIN%jar.exe" --create --no-manifest --date=2026-01-01T00:00:00Z --file "%~dp0build_local_out\ghub_mock.jar" ghubmock || exit /b 1
popd
echo.
echo Fingerprints (compare with SHA256SUMS.txt; they match only with the same Java version
echo and the same file order as the release build, so a difference here is not by itself a fault):
certutil -hashfile "%~dp0build_local_out\ghub.jar" SHA256
certutil -hashfile "%~dp0build_local_out\ghub_mock.jar" SHA256
endlocal
