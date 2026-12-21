#!/bin/sh

##############################################################################
#
#   Sightline Gradle wrapper script for POSIX (Linux / macOS / GitHub Actions)
#   Uses gradle/wrapper/gradle-wrapper.jar when present; otherwise bootstraps
#   the exact Gradle version pinned in gradle/wrapper/gradle-wrapper.properties
#   so CI builds (e.g. GitHub Actions) never hit system Gradle 9.x mismatches.
#
##############################################################################

set -eu

# Resolve project root directory
PRG="$0"
while [ -h "$PRG" ]; do
    ls_out=$(ls -ld "$PRG")
    link=$(expr "$ls_out" : '.*-> \(.*\)$')
    case "$link" in
        /*) PRG="$link" ;;
        *)  PRG="$(dirname "$PRG")/$link" ;;
    esac
done
APP_HOME=$(CDPATH= cd -- "$(dirname "$PRG")" && pwd -P)

WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
WRAPPER_PROPS="$APP_HOME/gradle/wrapper/gradle-wrapper.properties"

# Find Java
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
    JAVACMD="$(command -v java)"
else
    echo "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH." >&2
    exit 1
fi

# Standard wrapper execution when gradle-wrapper.jar exists
if [ -f "$WRAPPER_JAR" ]; then
    exec "$JAVACMD" \
        -Dorg.gradle.appname=gradlew \
        -classpath "$WRAPPER_JAR" \
        org.gradle.wrapper.GradleWrapperMain \
        "$@"
fi

# Fallback bootstrap: download & cache exact Gradle distribution from wrapper properties
GRADLE_VERSION="8.7"
DIST_URL="https://services.gradle.org/distributions/gradle-8.7-bin.zip"

if [ -f "$WRAPPER_PROPS" ]; then
    PROPS_URL=$(grep '^distributionUrl=' "$WRAPPER_PROPS" | head -n 1 | cut -d'=' -f2- | sed 's/\\:/:/g')
    if [ -n "$PROPS_URL" ]; then
        DIST_URL="$PROPS_URL"
        PARSED_VER=$(printf '%s' "$PROPS_URL" | sed -n 's/.*gradle-\([0-9][0-9.]*\)-.*/\1/p')
        if [ -n "$PARSED_VER" ]; then
            GRADLE_VERSION="$PARSED_VER"
        fi
    fi
fi

GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}"
CACHE_DIR="$GRADLE_HOME_DIR/wrapper/dists/sightline-gradle-$GRADLE_VERSION"
GRADLE_BIN="$CACHE_DIR/gradle-$GRADLE_VERSION/bin/gradle"

if [ ! -x "$GRADLE_BIN" ]; then
    mkdir -p "$CACHE_DIR"
    TMP_ZIP="$CACHE_DIR/gradle-$GRADLE_VERSION-bin.zip"
    echo "Downloading Gradle $GRADLE_VERSION from $DIST_URL ..."
    if command -v curl >/dev/null 2>&1; then
        curl -fSL --retry 3 --retry-delay 2 -o "$TMP_ZIP" "$DIST_URL"
    elif command -v wget >/dev/null 2>&1; then
        wget -q -O "$TMP_ZIP" "$DIST_URL"
    elif command -v python3 >/dev/null 2>&1; then
        python3 - "$DIST_URL" "$TMP_ZIP" << 'PYEOF'
import sys, urllib.request
urllib.request.urlretrieve(sys.argv[1], sys.argv[2])
PYEOF
    else
        echo "ERROR: No curl, wget, or python3 available to download Gradle $GRADLE_VERSION." >&2
        exit 1
    fi

    echo "Extracting Gradle $GRADLE_VERSION ..."
    if command -v unzip >/dev/null 2>&1; then
        unzip -q -o "$TMP_ZIP" -d "$CACHE_DIR"
    elif command -v python3 >/dev/null 2>&1; then
        python3 -m zipfile -e "$TMP_ZIP" "$CACHE_DIR"
    else
        echo "ERROR: No unzip or python3 available to extract $TMP_ZIP." >&2
        exit 1
    fi
    rm -f "$TMP_ZIP"
    chmod +x "$GRADLE_BIN"
fi

exec "$GRADLE_BIN" "$@"
