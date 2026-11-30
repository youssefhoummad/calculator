export JAVA_HOME=$(ls -d ~/jdk-17*); export PATH=$JAVA_HOME/bin:$PATH
set -e
SDK=$HOME/sdk; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
cd ~/calc; rm -rf out; mkdir -p out/classes out/dex
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34 --version-code ${VC:-1} --version-name ${VN:-1.0} out/res.zip
javac -encoding UTF-8 --release 8 -Xlint:-options -cp $AJ -d out/classes src/com/temzit/calculator/*.java
$BT/d8 --release --min-api 26 --lib $AJ --output out/dex out/classes/com/temzit/calculator/*.class
cd out/dex && zip -q ../base.apk classes.dex && cd ../..
$BT/zipalign -f 4 out/base.apk out/aligned.apk
