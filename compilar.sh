#!/bin/sh
# Ubuntu: apt install default-jdk-headless libandroid-23-java aapt apksigner dalvik-exchange zipalign
# A chave.jks identifica o aplicativo: guarde-a para poder instalar atualizacoes por cima.
set -e
cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build; mkdir -p build/gen build/cls
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $J -0 arsc -F build/a.apk
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath $J -d build/cls $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/cls
(cd build && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 build/a.apk build/b.apk
[ -f chave.jks ] || keytool -genkeypair -keystore chave.jks -storepass pausa-local -alias pausa -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Celular em Pausa"
apksigner sign --ks chave.jks --ks-pass pass:pausa-local --out Celular-em-Pausa.apk build/b.apk
