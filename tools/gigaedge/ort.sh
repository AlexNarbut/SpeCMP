#!/usr/bin/env bash
# Called in the cache directory. Use the same ONNX Runtime release for the headers and all binaries.
set -euo pipefail

ort_package() {
    local artifact="$1" ext="$2" sha="$3" version=1.23.2
    local name="$artifact-$version.$ext" cached
    local dest="$PWD/$name"
    if [[ ! -s "$dest" ]]; then
        for cached in "${GRADLE_USER_HOME:-$HOME/.gradle}"/caches/modules-2/files-2.1/com.microsoft.onnxruntime/"$artifact/$version"/*/"$name"; do
            if [[ -f "$cached" ]]; then cp "$cached" "$dest"; break; fi
        done
    fi
    if [[ ! -s "$dest" ]]; then
        curl -fsSL --retry 3 "https://repo.maven.apache.org/maven2/com/microsoft/onnxruntime/$artifact/$version/$name" -o "$dest.tmp"
        mv "$dest.tmp" "$dest"
    fi
    echo "$sha  $name" | verify_sha256
}

verify_sha256() {
    if command -v sha256sum >/dev/null 2>&1; then sha256sum -c -; else shasum -a 256 -c -; fi
}

ort_headers() {
    ort_package onnxruntime-android aar 82048d1f462218adae4ba76477089ab0ba76093d84f733540066db1a8ba6b827
    mkdir -p "$1/include/onnxruntime" "$1/lib"
    unzip -oqj onnxruntime-android-1.23.2.aar 'headers/*.h' -d "$1/include/onnxruntime"
}

ort_desktop() {
    ort_headers prefix
    ort_package onnxruntime jar e0ab4a1af57d2da09097202f2dfd691e390c82e81183314788ccde4cf7c3cc38
    local native=ai/onnxruntime/native
    case "$1" in
        windows_x64)
            unzip -oqj onnxruntime-1.23.2.jar "$native/win-x64/onnxruntime.dll" -d prefix/lib
            printf 'LIBRARY onnxruntime.dll\nEXPORTS\nOrtGetApiBase\n' > prefix/lib/onnxruntime.def
            MSYS2_ARG_CONV_EXCL='*' lib.exe /nologo /machine:x64 /def:prefix/lib/onnxruntime.def /out:prefix/lib/onnxruntime.lib
            ;;
        linux_*)
            local arch=x64
            [[ "$1" != linux_aarch64 ]] || arch=aarch64
            unzip -oqj onnxruntime-1.23.2.jar "$native/linux-$arch/libonnxruntime.so" -d prefix/lib
            ln -sf libonnxruntime.so prefix/lib/libonnxruntime.so.1
            ;;
    esac
}
