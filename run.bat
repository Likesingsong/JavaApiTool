@echo off
chcp 65001 >nul 2>&1
title Java API Viewer

set JAVA_HOME=D:\MartinSpace\Plugin\JDK\jdk17
set MAVEN_HOME=D:\MartinSpace\App\JetBrains\IntelliJ IDEA 2025.3.2\plugins\maven\lib\maven3
set M2_REPO=%USERPROFILE%\.m2\repository
set JAVAFX_VERSION=17.0.8
set APP_JAR=%~dp0target\java-api-viewer-1.0.0.jar
set MAIN_CLASS=com.javaapi.viewer.Main

if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] JDK not found: %JAVA_HOME%
    echo Please set JAVA_HOME to your JDK 17 installation path.
    pause
    exit /b 1
)

if not exist "%APP_JAR%" (
    echo [INFO] Application JAR not found, building with Maven...
    call "%MAVEN_HOME%\bin\mvn.cmd" clean package -DskipTests -f "%~dp0pom.xml"
    if errorlevel 1 (
        echo [ERROR] Maven build failed.
        pause
        exit /b 1
    )
)

set MODULE_PATH=%M2_REPO%\org\openjfx\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-web\%JAVAFX_VERSION%\javafx-web-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-web\%JAVAFX_VERSION%\javafx-web-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-media\%JAVAFX_VERSION%\javafx-media-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-media\%JAVAFX_VERSION%\javafx-media-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%-win.jar

"%JAVA_HOME%\bin\java.exe" --module-path "%MODULE_PATH%" --add-modules javafx.controls,javafx.fxml,javafx.web,javafx.media -cp "%APP_JAR%" %MAIN_CLASS% %*
