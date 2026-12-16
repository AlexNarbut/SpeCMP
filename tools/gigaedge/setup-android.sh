#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
base=$PWD
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-"$HOME/Library/Android/sdk"}}
ndk=${ANDROID_NDK_HOME:-"$sdk/ndk/27.0.12077973"}
abi=${GIGA_EDGE_ABI:-arm64-v8a}
case "$abi" in arm64-v8a|x86_64) ;; *) echo 'Use arm64-v8a or x86_64' >&2; exit 1 ;; esac
[[ -f "$ndk/build/cmake/android.toolchain.cmake" ]] || { echo "Set ANDROID_NDK_HOME to an installed NDK 27+" >&2; exit 1; }
case "${GIGA_EDGE_MODELS:-all}" in
    all|asr) parts=(tts asr eou); selection=all ;;
    tts) parts=(tts); selection=tts ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
for part in "${parts[@]}"; do
    if [[ ! -f ".cache/models/$part/model/standalone.yaml" || ! -d .cache/sources/eigen || ! -f .cache/sdk/.prepared
        || ! -f .cache/models/tts/model/compact.version ]]; then
        GIGA_EDGE_MODELS="$selection" ./setup.sh --prepare-only
        break
    fi
done
source ort.sh
cd .cache
prefix="$PWD/android-prefix-$abi"
native="android-native-$abi"
opts=(-G Ninja "-DCMAKE_TOOLCHAIN_FILE=$ndk/build/cmake/android.toolchain.cmake"
    "-DANDROID_ABI=$abi" -DANDROID_PLATFORM=android-24 -DANDROID_STL=c++_static
    -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON -DCMAKE_BUILD_TYPE=Release)
cmake "${opts[@]}" -S sdk/tools/dependencies -B "android-deps-$abi" -DBUILD_COMMON_DEPS=OFF \
    '-DSDK_DEPS=audiofile;jsoncpp;yaml-cpp;kissfft;eigen' -DDEPS_SOURCE_DIR="$PWD/sources" \
    -DCMAKE_INSTALL_PREFIX="$prefix"
CMAKE_BUILD_PARALLEL_LEVEL=4 cmake --build "android-deps-$abi" --parallel 3
ort_android "$prefix" "$abi"
cmake "${opts[@]}" -S .. -B "$native" -DCMAKE_PREFIX_PATH="$prefix" \
    -DCMAKE_FIND_ROOT_PATH_MODE_PACKAGE=BOTH -DCMAKE_FIND_ROOT_PATH_MODE_INCLUDE=BOTH \
    -DCMAKE_FIND_ROOT_PATH_MODE_LIBRARY=BOTH -DCMAKE_IGNORE_PATH='/opt/homebrew;/usr/local'
cmake --build "$native" --parallel 5 --target specmp_voice
out="android/$ORT_VERSION/jniLibs/$abi"
mkdir -p "$out" android/assets
cp "$prefix/lib/libonnxruntime.so" "$out/"
strip=("$ndk"/toolchains/llvm/prebuilt/*/bin/llvm-strip)
"${strip[0]}" --strip-unneeded "$native/libspecmp_voice.so" -o "$out/libspecmp_voice.so"
stage=$(mktemp -d "$PWD/android/assets-stage.XXXXXX")
trap 'rm -rf "$stage"' EXIT
for part in "${parts[@]}"; do
    [[ "$part" != tts ]] || continue
    mkdir -p "$stage/$part"
    cp -R "models/$part/model/." "$stage/$part/"
done
if [[ "${GIGA_EDGE_MODELS:-all}" != tts ]]; then
    "${PYTHON:-python3}" - "$base/../voice-test-backend/samples/ru_warmup.wav" "$stage/ru_warmup.pcm" <<'PYTHON'
import pathlib, sys, wave
with wave.open(sys.argv[1]) as sample:
    if (sample.getnchannels(), sample.getsampwidth(), sample.getframerate()) != (1, 2, 16000):
        sys.exit("Expected mono PCM16 16 kHz")
    pathlib.Path(sys.argv[2]).write_bytes(sample.readframes(sample.getnframes()))
PYTHON
fi
ca=${VOICE_LLM_CA_FILE:-$HOME/.codex/pandora-ca.pem}
if [[ -f "$ca" ]]; then openssl x509 -in "$ca" -outform pem -out "$stage/pandora.pem"; fi
if [[ -d android/assets/GigaEdge ]]; then mv android/assets/GigaEdge "$stage.old"; fi
mv "$stage" android/assets/GigaEdge
if [[ -d "$stage.old" ]]; then rm -rf "$stage.old"; fi
echo "Ready for ./gradlew -PgigaEdgeLab=true :androidApp:assembleGoogleDebug ($abi)"
