#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

toolsDir="$(cd -- ../tools && pwd)"
cliJar="$toolsDir/morphe-cli.jar"
r8Jar="$toolsDir/r8.jar"
androidJar="$toolsDir/platform34/android-34/android.jar"
gsonJar="$toolsDir/gson.jar"

mkdir -p build/patch build/extension build/extension-dex build/patch-dex build/test dist logs

echo "Step 1: Translations, lexicon, and HBC..."
python3 scripts/prepare_translations.py
python3 scripts/prepare_lexicon.py
python3 scripts/translate_hbc.py

echo "Step 2: Compile extension..."
find src/extension ../../../shared/glass-core/src/main/java -name "*.java" > /tmp/ext_sources.txt
javac -encoding UTF-8 --release 8 -cp "$androidJar" -d build/extension @/tmp/ext_sources.txt
jar cf build/extension.jar -C build/extension .
java -cp "$r8Jar" com.android.tools.r8.D8 --release --min-api 24 --lib "$androidJar" --output build/extension-dex build/extension.jar

echo "Step 3: Compile patch..."
find src/patch -name "*.java" > /tmp/patch_sources.txt
javac -encoding UTF-8 --release 11 -cp "$cliJar:$gsonJar" -d build/patch @/tmp/patch_sources.txt
jar cf build/patch.jar -C build/patch .
java -cp "$r8Jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$androidJar" --classpath "$cliJar" --output build/patch-dex build/patch.jar "$gsonJar"

echo "Step 4: Packaging .mpp..."
python3 scripts/package.py

echo "Step 5: Verify Morphe bundle..."
java -Dfile.encoding=UTF-8 -jar "$cliJar" list-patches --patches=dist/buwin-keyboard-0.1.2.mpp

echo "Build successfully finished!"
