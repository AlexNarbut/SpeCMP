#!/usr/bin/env bash
set -euo pipefail

ORT_VERSION=$(tr -d '\r\n' < "$(dirname "${BASH_SOURCE[0]}")/ort.version")
ORT_API=${ORT_VERSION#*.}
ORT_API=${ORT_API%%.*}

verify_sha256() {
    if command -v sha256sum >/dev/null 2>&1; then sha256sum -c -; else shasum -a 256 -c -; fi
}

# Run from .cache. Never extract a partial or unverified download.
ort_fetch() {
    local repo="$1" name="$2" sha="$3" cached="${4:-}"
    local file="ort-downloads/$name" tmp="ort-downloads/$name.tmp.$$"
    mkdir -p ort-downloads
    if [[ -f "$cached" ]]; then file="$cached"; fi
    if [[ ! -s "$file" ]]; then
        curl -fsSL --retry 3 "https://github.com/$repo/releases/download/v$ORT_VERSION/$name" -o "$tmp"
        echo "$sha  $tmp" | verify_sha256
        mv "$tmp" "$file"
    else
        echo "$sha  $file" | verify_sha256
    fi
    ORT_ARCHIVE="$file"
}

ort_check_headers() {
    local file="$1/include/onnxruntime/onnxruntime_c_api.h"
    grep -Eq "^#define[[:space:]]+ORT_API_VERSION[[:space:]]+$ORT_API[[:space:]]*$" "$file" || {
        echo "Expected ORT API $ORT_API from ONNX Runtime $ORT_VERSION in $file" >&2
        exit 1
    }
}

ort_linux_archive() {
    local sha
    case "$1" in
        aarch64) sha=f020b3d31106cc7db03889b4a5c21e7c38ce4a09ad26119c11d1ad6d3fa0ec04 ;;
        x64) sha=d7209b8751b27b862b0c76332c2e20e203396edb5dab700ecf4bb485cf147415 ;;
        *) echo "Unsupported Linux architecture $1" >&2; exit 1 ;;
    esac
    ort_fetch microsoft/onnxruntime "onnxruntime-linux-$1-$ORT_VERSION.tgz" "$sha"
}

ort_tar_headers() {
    local dest="$1/include/onnxruntime"
    mkdir -p "$dest"
    tar -xzf "$ORT_ARCHIVE" --strip-components=2 -C "$dest" "onnxruntime-linux-$2-$ORT_VERSION/include"
}

ort_android() {
    local prefix="$1" abi="$2"
    # The 1.28.2 Android zip has API 26 headers. Use Microsoft's platform-neutral API 28 headers.
    ort_linux_archive aarch64
    ort_tar_headers "$prefix" aarch64
    ort_check_headers "$prefix"
    ort_fetch csukuangfj/onnxruntime-libs "onnxruntime-android-$ORT_VERSION.zip" \
        01518867f78241138b6aa25925802e843a4fa9085af8d303d49e35bbb52aff4d
    mkdir -p "$prefix/lib"
    unzip -oqj "$ORT_ARCHIVE" "jni/$abi/libonnxruntime.so" -d "$prefix/lib"
}

ort_desktop() {
    mkdir -p prefix/include/onnxruntime prefix/lib
    case "$1" in
        macos)
            ort_fetch csukuangfj/onnxruntime-libs "onnxruntime-osx-universal2-$ORT_VERSION.zip" \
                b5033fb68b907fb31b80f9735f4d97270de5a1958f3234f5ffd09ee6ae0d0191
            unzip -oqj "$ORT_ARCHIVE" '*/include/onnxruntime*.h' -d prefix/include/onnxruntime
            unzip -oqj "$ORT_ARCHIVE" '*/lib/libonnxruntime.dylib' -d prefix/lib
            ;;
        windows_x64)
            ort_fetch microsoft/onnxruntime "onnxruntime-win-x64-$ORT_VERSION.zip" \
                c4eedd29489d5feca21866d054638416f3655bf6b18851b3b6b85c8313e95c35
            unzip -oqj "$ORT_ARCHIVE" '*/include/onnxruntime*.h' -d prefix/include/onnxruntime
            unzip -oqj "$ORT_ARCHIVE" '*/lib/onnxruntime.dll' '*/lib/onnxruntime.lib' -d prefix/lib
            ;;
        linux_x86_64|linux_aarch64)
            local arch=x64
            [[ "$1" != linux_aarch64 ]] || arch=aarch64
            ort_linux_archive "$arch"
            ort_tar_headers prefix "$arch"
            tar -xOzf "$ORT_ARCHIVE" "onnxruntime-linux-$arch-$ORT_VERSION/lib/libonnxruntime.so.$ORT_VERSION" \
                > prefix/lib/libonnxruntime.so
            ln -sf libonnxruntime.so prefix/lib/libonnxruntime.so.1
            ;;
        *) echo "Unsupported ONNX Runtime target $1" >&2; exit 1 ;;
    esac
    ort_check_headers prefix
}

ort_ios() {
    local tag=${ORT_VERSION//./_}
    local cache="$HOME/Library/Caches/org.swift.swiftpm/artifacts"
    local swiftpm="https___github_com_csukuangfj_onnxruntime_libs_releases_download_v${tag}_onnxruntime_ios_static_xcframework_${tag}_xcframework_zip"
    ort_fetch csukuangfj/onnxruntime-libs "onnxruntime-ios-static-xcframework-$ORT_VERSION.xcframework.zip" \
        2c2299acbb461d26d4bac4bc85985d40e7c7177ed6072703ae0846d88b0b4599 "$cache/$swiftpm"
    unzip -qo "$ORT_ARCHIVE" 'onnxruntime.xcframework/ios-arm64/*' -d ios-ort
    local framework=ios-ort/onnxruntime.xcframework/ios-arm64/onnxruntime.framework
    mkdir -p ios-prefix/include/onnxruntime ios-prefix/lib
    cp "$framework"/Headers/*.h ios-prefix/include/onnxruntime/
    cp "$framework/onnxruntime" ios-prefix/lib/libonnxruntime.a
    ort_check_headers ios-prefix
}
