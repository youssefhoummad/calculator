#!/bin/bash
# Plain-Java unit tests (Engine, Strings, language resolution, Arabic-literal coverage).
set -e
export LC_ALL=C.UTF-8
AJ=${ANDROID_HOME:-$HOME/sdk}/platforms/android-34/android.jar
rm -rf /tmp/tout; mkdir -p /tmp/tout
javac -encoding UTF-8 -d /tmp/tout -cp $AJ src/com/temzit/calculator/*.java test/com/temzit/calculator/Tests.java
java -cp /tmp/tout:$AJ com.temzit.calculator.Tests
