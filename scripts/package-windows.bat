@echo off
setlocal EnableExtensions

cd /d "%~dp0\.."

if not defined JAVA_HOME (
  echo Defina JAVA_HOME apontando para um JDK com jpackage/jlink.
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"

where jpackage >nul 2>&1
if errorlevel 1 (
  echo jpackage nao encontrado no PATH/JAVA_HOME.
  exit /b 1
)

where mvn >nul 2>&1
if errorlevel 1 (
  echo Maven ^(mvn^) nao encontrado no PATH.
  exit /b 1
)

for /f "usebackq delims=" %%v in (`mvn -q -DforceStdout help:evaluate -Dexpression=project.version`) do set "APP_VERSION=%%v"
for /f "usebackq delims=" %%v in (`mvn -q -DforceStdout help:evaluate -Dexpression=javafx.version`) do set "JAVAFX_VERSION=%%v"

set "MAIN_JAR=bm-pdv-%APP_VERSION%.jar"
set "MAIN_CLASS=br.com.mercadinho.Main"
set "ICON=%CD%\src\main\resources\icons\bm-pdv.ico"
set "INPUT=%CD%\target\jpackage-input"
set "RUNTIME=%CD%\target\runtime"
set "DIST=%CD%\dist"
set "M2=%USERPROFILE%\.m2\repository\org\openjfx"

echo ==^> Compilando e montando classpath ^(sem JavaFX^)...
call mvn -q -DskipTests package
if errorlevel 1 exit /b 1

if not exist "%INPUT%\%MAIN_JAR%" (
  echo JAR nao encontrado: %INPUT%\%MAIN_JAR%
  exit /b 1
)

set "JAVAFX_MP=%M2%\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%.jar;%M2%\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%-win.jar;%M2%\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%.jar;%M2%\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%-win.jar;%M2%\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%.jar;%M2%\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%-win.jar;%M2%\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%.jar;%M2%\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%-win.jar"

echo ==^> Gerando runtime com jlink ^(JDK + JavaFX^)...
if exist "%RUNTIME%" rmdir /s /q "%RUNTIME%"
jlink --strip-debug --no-header-files --no-man-pages --compress=zip-6 --module-path "%JAVAFX_MP%" --add-modules java.base,java.desktop,java.logging,java.naming,java.sql,java.xml,jdk.unsupported,jdk.localedata,jdk.crypto.ec,jdk.crypto.cryptoki,javafx.base,javafx.graphics,javafx.controls,javafx.fxml --output "%RUNTIME%"
if errorlevel 1 exit /b 1

if not exist "%DIST%" mkdir "%DIST%"

echo ==^> Empacotando EXE ^(requer WiX Toolset^)...
jpackage --type exe --name "BM PDV" --app-version %APP_VERSION% --description "BM PDV - sistema de ponto de venda" --vendor "Brian Monteiro" --runtime-image "%RUNTIME%" --input "%INPUT%" --main-jar "%MAIN_JAR%" --main-class %MAIN_CLASS% --icon "%ICON%" --dest "%DIST%" --java-options "--enable-native-access=ALL-UNNAMED" --win-menu --win-shortcut
if errorlevel 1 (
  echo.
  echo Falha no jpackage. No Windows, instale o WiX Toolset:
  echo https://wixtoolset.org/
  exit /b 1
)

echo.
echo Pacote gerado em %DIST%
dir /b "%DIST%\*.exe"
echo.
echo Instale com dois cliques no instalador .exe
endlocal
