#!/bin/bash
# Staged build, so a single run never exceeds the command timeout: parts.sh 1|2|3
set -e
: "${KS_PASS:?KS_PASS not set}"
P=/workspace/noortube
VER=$(grep -m1 '^VER=' $P/build/build.sh | sed 's/VER=\([0-9.]*\).*/\1/')
BT=/tmp/sdk/bt/android-14
LIB=$P/libs
AJ=/workspace/sdk/platforms/android-35/android.jar
OUT=$P/build/out
case "$1" in
1a)
  rm -rf $OUT; mkdir -p $OUT/gen $OUT/classes $OUT/dex
  $BT/aapt2 compile --dir $P/res -o $OUT/res.zip
  AARFLATS=""
  for d in $P/aarres/*/res; do [ -d "$d" ] || continue; n=$(basename $(dirname $d))
    $BT/aapt2 compile --dir "$d" -o $OUT/res-$n.zip; AARFLATS="$AARFLATS $OUT/res-$n.zip"; done
  $BT/aapt2 link -o $OUT/base.apk -I $AJ --manifest $P/AndroidManifest.xml \
     -A $P/assets --java $OUT/gen --min-sdk-version 21 --target-sdk-version 34 $OUT/res.zip $AARFLATS
  echo "PART1a OK";;
1b)
  LIBRCP=$(ls $LIB/*.jar | tr '\n' ':')
  /tmp/jdk17/bin/javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $AJ -classpath "$AJ:$LIBRCP" \
     -d $OUT/classes $(find $P/src $OUT/gen -name '*.java') > $OUT/javac.log 2>&1 || true
  if grep -q "error:" $OUT/javac.log; then grep "error:" $OUT/javac.log | head -20; echo "PART1b FAILED"; exit 1; fi
  cp -r $P/assets/fonts $OUT/ 2>/dev/null || true
  echo "PART1b OK";;
1)
  rm -rf $OUT; mkdir -p $OUT/gen $OUT/classes $OUT/dex
  $BT/aapt2 compile --dir $P/res -o $OUT/res.zip
  AARFLATS=""
  for d in $P/aarres/*/res; do [ -d "$d" ] || continue; n=$(basename $(dirname $d))
    $BT/aapt2 compile --dir "$d" -o $OUT/res-$n.zip; AARFLATS="$AARFLATS $OUT/res-$n.zip"; done
  $BT/aapt2 link -o $OUT/base.apk -I $AJ --manifest $P/AndroidManifest.xml \
     -A $P/assets --java $OUT/gen --min-sdk-version 21 --target-sdk-version 34 $OUT/res.zip $AARFLATS
  LIBRCP=$(ls $LIB/*.jar | tr '\n' ':')
  /tmp/jdk17/bin/javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $AJ -classpath "$AJ:$LIBRCP" \
     -d $OUT/classes $(find $P/src $OUT/gen -name '*.java') > $OUT/javac.log 2>&1 || true
  if grep -q "error:" $OUT/javac.log; then grep "error:" $OUT/javac.log | head -20; echo "PART1 FAILED"; exit 1; fi
  cp -r $P/assets/fonts $OUT/ 2>/dev/null || true
  echo "PART1 OK";;
2)
  $BT/d8 --min-api 21 --lib $AJ --output $OUT/dex $(find $OUT/classes -name '*.class') $(ls $LIB/*.jar) 2>&1 | grep -v '^Warning' | head -5
  ls $OUT/dex; echo "PART2 OK";;
3)
  cd $OUT && cp base.apk app.apk && zip -q -j app.apk $(cd $OUT/dex && ls classes*.dex | sed 's|^|dex/|')
  $BT/zipalign -f 4 app.apk app-aligned.apk
  $BT/apksigner sign --ks $P/build/ks.jks --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
     --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false \
     --out $OUT/tabsiratube-$VER.apk $OUT/app-aligned.apk
  $BT/apksigner verify $OUT/tabsiratube-$VER.apk && echo "SIGN OK"
  unzip -l $OUT/tabsiratube-$VER.apk | grep -E ' classes.*dex'
  echo "PART3 OK $VER";;
esac
