#!/bin/bash
set -e
: "${KS_PASS:?KS_PASS is not set - export KS_PASS=<keystore password> before building (see keystore-details.txt in the Drive backup folder)}"
P=/workspace/noortube
VER=2.0.0   # bump this + AndroidManifest versionCode/versionName together
BT=/tmp/sdk/bt/android-14
LIB=$P/libs
JAVAC=/tmp/jdk17/bin/javac
AJ=/workspace/sdk/platforms/android-35/android.jar
OUT=$P/build/out
rm -rf $OUT; mkdir -p $OUT/gen $OUT/classes $OUT/dex
$BT/aapt2 compile --dir $P/res -o $OUT/res.zip
# Third-party AAR resources (ExoPlayer error strings, androidx.core) compiled separately, linked together.
AARFLATS=""
for d in $P/aarres/*/res; do
  [ -d "$d" ] || continue
  n=$(basename $(dirname $d))
  $BT/aapt2 compile --dir "$d" -o $OUT/res-$n.zip
  AARFLATS="$AARFLATS $OUT/res-$n.zip"
done
$BT/aapt2 link -o $OUT/base.apk -I $AJ --manifest $P/AndroidManifest.xml \
   -A $P/assets --java $OUT/gen --min-sdk-version 21 --target-sdk-version 34 $OUT/res.zip $AARFLATS
LIBRCP=$(ls $LIB/*.jar | tr '\n' ':')
$JAVAC -encoding UTF-8 -source 8 -target 8 -bootclasspath $AJ -classpath "$AJ:$LIBRCP" -d $OUT/classes \
   $(find $P/src $OUT/gen -name '*.java') > $OUT/javac.log 2>&1 || true
if grep -q "error:" $OUT/javac.log; then grep "error:" $OUT/javac.log | head -30; echo "BUILD FAILED: javac errors"; exit 1; fi
cp -r $P/assets/fonts $OUT/ 2>/dev/null || true
$BT/d8 --min-api 21 --lib $AJ --output $OUT/dex $(find $OUT/classes -name '*.class') $(ls $LIB/*.jar)
cd $OUT && cp base.apk app.apk && zip -q -j app.apk $(cd $OUT/dex && ls classes*.dex | sed 's|^|dex/|')
$BT/zipalign -f 4 app.apk app-aligned.apk
if [ ! -f $P/build/ks.jks ]; then
  keytool -genkeypair -keystore $P/build/ks.jks -alias tabsiratube -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=TabsiraTube, O=TabsiraTube, C=EG" 2>&1 | tail -2
fi
$BT/apksigner sign --ks $P/build/ks.jks --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
   --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false \
   --out $OUT/tabsiratube-$VER.apk $OUT/app-aligned.apk
$BT/apksigner verify --print-certs $OUT/tabsiratube-$VER.apk | head -5
# GUARD: classes.dex must be at the APK root or Android 8.1 fails dexopt at install
if ! unzip -l $OUT/tabsiratube-$VER.apk | grep -qE ' classes\.dex$'; then
  echo "BUILD FAILED: no root classes.dex in APK (dex/classes.dex path bug)"; exit 1
fi
if unzip -l $OUT/tabsiratube-$VER.apk | grep -qE ' dex/classes\.dex$'; then
  echo "BUILD FAILED: dex still nested under dex/"; exit 1
fi
echo "GUARD OK: root classes.dex present"
ls -l $OUT/tabsiratube-$VER.apk
