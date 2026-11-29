#!/bin/bash
GRADLE_VERSION="7.0"
GRADLE_ZIP_TYPE="bin" # or "all" for source and docs
GRADLE_URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-${GRADLE_ZIP_TYPE}.zip"
WRAPPER_DIR="gradle/wrapper"
WRAPPER_JAR="${WRAPPER_DIR}/gradle-wrapper.jar"
WRAPPER_PROPERTIES="${WRAPPER_DIR}/gradle-wrapper.properties"

if [ ! -f "${WRAPPER_JAR}" ]; then
    echo "Downloading Gradle wrapper jar..."
    mkdir -p "${WRAPPER_DIR}"
    wget -q "${GRADLE_URL}" -O /tmp/gradle_distribution.zip
    unzip -q /tmp/gradle_distribution.zip -d /tmp/gradle_extracted
    cp /tmp/gradle_extracted/gradle-${GRADLE_VERSION}/lib/gradle-wrapper-${GRADLE_VERSION}.jar "${WRAPPER_JAR}"
    rm -rf /tmp/gradle_distribution.zip /tmp/gradle_extracted
    echo "Gradle wrapper jar downloaded."
fi

if [ ! -f "${WRAPPER_PROPERTIES}" ]; then
    echo "Creating gradle-wrapper.properties..."
    mkdir -p "${WRAPPER_DIR}"
    cat << EOF > "${WRAPPER_PROPERTIES}"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=${GRADLE_URL}
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
EOF
    echo "gradle-wrapper.properties created."
fi

echo "Ensuring gradlew executable..."
chmod +x gradlew
chmod +x gradlew.bat
