#!/bin/bash
# Plain-Java unit tests (Engine, Strings, language resolution, Arabic-literal coverage).
set -e
export LC_ALL=C.UTF-8
SDK=${ANDROID_HOME:-$HOME/sdk}
AJ=$SDK/platforms/android-34/android.jar
BT=$SDK/build-tools/34.0.0
rm -rf /tmp/tout /tmp/rgen; mkdir -p /tmp/tout /tmp/rgen
# R.java comes from aapt2, the same way the release build makes it
$BT/aapt2 compile --dir res -o /tmp/rgen/res.zip
$BT/aapt2 link -o /tmp/rgen/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34 --version-code 1 --version-name ci --java /tmp/rgen /tmp/rgen/res.zip
javac -encoding UTF-8 -d /tmp/tout -cp $AJ /tmp/rgen/com/temzit/calculator/R.java src/com/temzit/calculator/*.java test/com/temzit/calculator/Tests.java
java -cp /tmp/tout:$AJ com.temzit.calculator.Tests
