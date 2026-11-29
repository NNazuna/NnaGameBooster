@rem Gradle wrapper script for NnaGameBooster

set APP_HOME=%~dp0
set APP_NAME=NnaGameBooster

set DIRNAME=%APP_HOME%
if "%DIRNAME%" == "" set DIRNAME=.
set APP_BASE_NAME=%~n0
set HOME=%HOMEDRIVE%%HOMEPATH%

set GRADLE_USER_HOME=%GRADLE_USER_HOME%~%HOME%\.gradle

if exist "%JAVA_HOME%\bin\java.exe" set JAVACMD=%JAVA_HOME%\bin\java.exe
if not exist "%JAVACMD%" set JAVACMD=java.exe

set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar

"%JAVACMD%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
