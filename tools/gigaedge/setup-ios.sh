#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
selection=${GIGA_EDGE_MODELS:-all}
case "$selection" in
    all) parts=(tts asr eou) ;;
    tts) parts=(tts) ;;
    asr) parts=(asr eou) ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
for part in "${parts[@]}"; do
    if [[ ! -f ".cache/models/$part/model/standalone.yaml" || ! -d .cache/sources/eigen ]]; then
        ./setup.sh
        break
    fi
done
./setup-ios-tls.sh
cd .cache
opts=(-G Ninja -DCMAKE_SYSTEM_NAME=iOS -DCMAKE_OSX_ARCHITECTURES=arm64 -DCMAKE_OSX_DEPLOYMENT_TARGET=17.2
    -DCMAKE_OSX_SYSROOT=iphoneos -DCMAKE_BUILD_TYPE=Release)
cmake "${opts[@]}" -S sdk/tools/dependencies -B ios-deps -DBUILD_COMMON_DEPS=OFF \
    '-DSDK_DEPS=audiofile;jsoncpp;yaml-cpp;kissfft;eigen' -DDEPS_SOURCE_DIR="$PWD/sources" \
    -DCMAKE_INSTALL_PREFIX="$PWD/ios-prefix"
CMAKE_BUILD_PARALLEL_LEVEL=4 cmake --build ios-deps --parallel 3

ort=https://github.com/csukuangfj/onnxruntime-libs/releases/download/v1.28.2/onnxruntime-ios-static-xcframework-1.28.2.xcframework.zip
archive="$HOME/Library/Caches/org.swift.swiftpm/artifacts/https___github_com_csukuangfj_onnxruntime_libs_releases_download_v1_28_2_onnxruntime_ios_static_xcframework_1_28_2_xcframework_zip"
if [[ ! -f "$archive" ]]; then
    archive="$PWD/ios-ort.zip"
    [[ -f "$archive" ]] || curl -fsSL --retry 3 "$ort" -o "$archive"
fi
echo "2c2299acbb461d26d4bac4bc85985d40e7c7177ed6072703ae0846d88b0b4599  $archive" | shasum -a 256 -c -
unzip -qo "$archive" 'onnxruntime.xcframework/ios-arm64/*' -d ios-ort
framework=ios-ort/onnxruntime.xcframework/ios-arm64/onnxruntime.framework
mkdir -p ios-prefix/include/onnxruntime
cp "$framework"/Headers/*.h ios-prefix/include/onnxruntime/
cp "$framework/onnxruntime" ios-prefix/lib/libonnxruntime.a
cmake "${opts[@]}" -S .. -B ios-native -DCMAKE_FIND_ROOT_PATH_MODE_PACKAGE=BOTH -DCMAKE_FIND_ROOT_PATH_MODE_INCLUDE=BOTH
cmake --build ios-native --parallel 6 --target voice-ios
find ios-native/sdk -name '*.a' > ios-native/parts.txt
xcrun libtool -static -no_warning_for_no_symbols -o libVoiceLab.a ios-native/libvoice-ios.a \
    -filelist ios-native/parts.txt ios-prefix/lib/*.a tls/prefix/lib/{libcurl,libssl,libcrypto}.a
cat > VoiceLab.xcconfig <<'CONFIG'
GIGA_EDGE_LAB[config=Debug][sdk=iphoneos*] = YES
SWIFT_ACTIVE_COMPILATION_CONDITIONS[config=Debug][sdk=iphoneos*] = $(inherited) DEBUG GIGA_EDGE_LAB
SWIFT_OBJC_BRIDGING_HEADER[config=Debug][sdk=iphoneos*] = $(SRCROOT)/../tools/gigaedge/VoiceEngine.h
OTHER_LDFLAGS[config=Debug][sdk=iphoneos*] = $(inherited) "$(SRCROOT)/../tools/gigaedge/.cache/libVoiceLab.a" -lc++ -framework CoreML -framework Accelerate
CONFIG
echo "GIGA_EDGE_MODELS[config=Debug][sdk=iphoneos*] = $selection" >> VoiceLab.xcconfig
