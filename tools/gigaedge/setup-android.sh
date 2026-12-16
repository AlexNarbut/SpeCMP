#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
base=$PWD
native_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }
case "$(uname -s)" in Darwin) sdk="$HOME/Library/Android/sdk" ;; *) sdk="$HOME/Android/Sdk" ;; esac
sdk=$(native_path "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$sdk}}")
ndk=${ANDROID_NDK_HOME:-$sdk/ndk/27.0.12077973}
if [[ -z "${ANDROID_NDK_HOME:-}" && ! -d "$ndk" ]]; then
    newest=$(ls "$sdk/ndk" 2>/dev/null | sort -t. -k1,1n -k2,2n -k3,3n | tail -1)
    if [[ "${newest%%.*}" -ge 27 ]]; then ndk="$sdk/ndk/$newest"; fi
fi
ndk=$(native_path "$ndk")
abi=${GIGA_EDGE_ABI:-arm64-v8a}
case "$abi" in arm64-v8a|x86_64) ;; *) echo 'Use arm64-v8a or x86_64' >&2; exit 1 ;; esac
[[ -f "$ndk/build/cmake/android.toolchain.cmake" ]] || {
    echo "No NDK in $ndk. Run: sdkmanager 'ndk;27.0.12077973', or set ANDROID_NDK_HOME to NDK 27+" >&2
    exit 1
}
case "${GIGA_EDGE_MODELS:-all}" in
    all|asr) parts=(tts asr eou); selection=all ;;
    tts) parts=(tts); selection=tts ;;
    *) echo "GIGA_EDGE_MODELS must be all, tts or asr" >&2; exit 1 ;;
esac
export GIGA_EDGE_MODELS="$selection"
if [[ -d .cache/sources/eigen && -f .cache/sdk/.prepared ]]; then ./models.sh; else ./setup.sh --prepare-only; fi
source ort.sh
cd .cache
cache=$(native_path "$PWD")
prefix="$cache/android-prefix-$abi"
native="android-native-$abi"
opts=(-G Ninja "-DCMAKE_TOOLCHAIN_FILE=$ndk/build/cmake/android.toolchain.cmake"
    "-DANDROID_ABI=$abi" -DANDROID_PLATFORM=android-24 -DANDROID_STL=c++_static
    -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON -DCMAKE_BUILD_TYPE=Release)
cmake "${opts[@]}" -S sdk/tools/dependencies -B "android-deps-$abi" -DBUILD_COMMON_DEPS=OFF \
    '-DSDK_DEPS=audiofile;jsoncpp;yaml-cpp;kissfft;eigen' -DDEPS_SOURCE_DIR="$cache/sources" \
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
strip=("$ndk"/toolchains/llvm/prebuilt/*/bin/llvm-strip*)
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
lab=""
if [[ "$selection" == all ]]; then lab="-PgigaEdgeLab=true "; fi
echo "Ready for ./gradlew $lab:androidApp:assembleDebug ($abi)"
