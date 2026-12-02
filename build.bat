@echo off
rem Builds quiz-generator.jar on Windows. Requirements: JDK 17+ (javac/jar on PATH).
setlocal
cd /d "%~dp0"

set GSON=lib\gson-2.10.1.jar
set OUT=out
set JAR=quiz-generator.jar

if exist %OUT% rmdir /s /q %OUT%
mkdir %OUT%

echo ^>^> Compiling sources...
javac -encoding UTF-8 -cp %GSON% -d %OUT% src\ru\quizgen\model\*.java src\ru\quizgen\parser\*.java src\ru\quizgen\render\*.java src\ru\quizgen\Main.java
if errorlevel 1 exit /b 1

echo ^>^> Packaging %JAR%...
mkdir jar-build 2>nul
xcopy /e /i /q /y %OUT%\* jar-build\ >nul
cd jar-build
"%JAVA_HOME%\bin\jar" xf ..\%GSON%
echo Manifest-Version: 1.0> META-INF\MANIFEST.MF
echo Main-Class: ru.quizgen.Main>> META-INF\MANIFEST.MF
"%JAVA_HOME%\bin\jar" cfe ..\%JAR% ru.quizgen.Main .
cd ..
rmdir /s /q jar-build

echo ^>^> Done: %JAR%
echo.
echo Run it:  java -jar %JAR% examples\quiz.dsl quiz.html
endlocal
