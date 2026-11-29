#!/usr/bin/env bash

# Gradle wrapper script for NnaGameBooster

APP_HOME=$(cd "$(dirname "$0")" && pwd)
APP_NAME="NnaGameBooster"

GRADLE_USER_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
GRADLE_USER_HOME_DIR="$GRADLE_USER_HOME"

if [ -n "$JAVA_HOME" ] ; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi

CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

exec "$JAVACMD" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"
