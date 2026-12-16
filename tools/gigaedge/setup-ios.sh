#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
selection=${GIGA_EDGE_MODELS:-all}
case "$selection" in
    all|asr) parts=(tts asr eou); selection=all ;;
    tts) parts=(tts) ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
for part in "${parts[@]}"; do
    if [[ ! -f ".cache/models/$part/model/standalone.yaml" || ! -d .cache/sources/eigen
        || ! -f .cache/models/tts/model/compact.version ]]; then
        GIGA_EDGE_MODELS="$selection" ./setup.sh --prepare-only
        break
    fi
done
lab=OFF
if [[ "$selection" != tts ]]; then
    ./setup-ios-tls.sh
    lab=ON
fi
source ort.sh
cd .cache
opts=(-G Ninja -DCMAKE_SYSTEM_NAME=iOS -DCMAKE_OSX_ARCHITECTURES=arm64 -DCMAKE_OSX_DEPLOYMENT_TARGET=17.2
    -DCMAKE_OSX_SYSROOT=iphoneos -DCMAKE_BUILD_TYPE=Release)
cmake "${opts[@]}" -S sdk/tools/dependencies -B ios-deps -DBUILD_COMMON_DEPS=OFF \
    '-DSDK_DEPS=audiofile;jsoncpp;yaml-cpp;kissfft;eigen' -DDEPS_SOURCE_DIR="$PWD/sources" \
    -DCMAKE_INSTALL_PREFIX="$PWD/ios-prefix"
CMAKE_BUILD_PARALLEL_LEVEL=4 cmake --build ios-deps --parallel 3

ort_ios
cmake "${opts[@]}" -S .. -B ios-native -DVOICE_LAB="$lab" -DCMAKE_FIND_ROOT_PATH_MODE_PACKAGE=BOTH -DCMAKE_FIND_ROOT_PATH_MODE_INCLUDE=BOTH
cmake --build ios-native --parallel 6 --target voice-ios
find ios-native/sdk -name '*.a' > ios-native/parts.txt
xcrun libtool -static -no_warning_for_no_symbols -o libVoiceTts.a ios-native/libvoice-ios.a \
    -filelist ios-native/parts.txt ios-prefix/lib/*.a
cp ../ort.version libVoiceTts.a.version
if [[ "$lab" == OFF ]]; then
    : > VoiceLab.xcconfig
    exit 0
fi
cmake --build ios-native --parallel 4 --target voice-lab-client
xcrun libtool -static -no_warning_for_no_symbols -o libVoiceLab.a libVoiceTts.a ios-native/libvoice-lab-client.a \
    tls/prefix/lib/{libcurl,libssl,libcrypto}.a
cp ../ort.version libVoiceLab.a.version
cat > VoiceLab.xcconfig <<'CONFIG'
GIGA_EDGE_LAB[config=Debug][sdk=iphoneos*] = YES
GIGA_EDGE_LIBRARY[config=Debug][sdk=iphoneos*] = libVoiceLab.a
SWIFT_ACTIVE_COMPILATION_CONDITIONS[config=Debug][sdk=iphoneos*] = $(inherited) DEBUG GIGA_EDGE_TTS GIGA_EDGE_LAB
CONFIG
