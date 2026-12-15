#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p .cache/tls
cd .cache/tls
prefix="$PWD/prefix"
ssl=openssl-3.5.10
curl_src=curl-8.24.0

source_archive() {
    local dir=$1 file=$2 url=$3 sha=$4
    if [[ ! -f "$file" ]]; then
        curl -fsSL --retry 3 "$url/$file" -o "$file.tmp"
        mv "$file.tmp" "$file"
    fi
    echo "$sha  $file" | shasum -a 256 -c -
    if [[ ! -d "$dir" ]]; then
        tar -xf "$file"
    fi
}

source_archive "$ssl" "$ssl.tar.gz" "https://github.com/openssl/openssl/releases/download/$ssl" \
    809c73022dfbda5dc7c6c6908cb838d59cbbace61c02f4e6b5cbf0b3c456ca03
source_archive "$curl_src" "$curl_src.tar.xz" https://curl.se/download \
    fc2186817a3966cc99567da5d7284bcd5ed0538d654a634f666ebeeeebe4b174

if [[ ! -f "$prefix/lib/libssl.a" || ! -f "$prefix/lib/libcrypto.a" || ! -f "$prefix/.$ssl" ]]; then
    (
        cd "$ssl"
        ./Configure ios64-xcrun --prefix="$prefix" --libdir=lib --openssldir=/etc/ssl \
            no-shared no-tests no-engine no-module no-dso no-autoload-config -mios-version-min=17.2
        make -j6 build_libs
        make install_dev
        touch "$prefix/.$ssl"
    )
fi

disable=()
for feature in ALTSVC COOKIES DICT DOH FILE FTP GOPHER IMAP IPFS LDAP MQTT POP3 PROXY RTSP SMTP TELNET TFTP WEBSOCKETS; do
    disable+=("-DCURL_DISABLE_${feature}=ON")
done
cmake -G Ninja -S "$curl_src" -B "build-$curl_src" \
    -DCMAKE_SYSTEM_NAME=iOS -DCMAKE_OSX_ARCHITECTURES=arm64 -DCMAKE_OSX_SYSROOT=iphoneos \
    -DCMAKE_OSX_DEPLOYMENT_TARGET=17.2 -DCMAKE_BUILD_TYPE=Release -DCMAKE_INSTALL_PREFIX="$prefix" \
    -DCMAKE_FIND_ROOT_PATH="$prefix" -DOPENSSL_ROOT_DIR="$prefix" -DCURL_USE_PKGCONFIG=OFF \
    -DOPENSSL_USE_STATIC_LIBS=TRUE -DOPENSSL_SSL_LIBRARY="$prefix/lib/libssl.a" \
    -DOPENSSL_CRYPTO_LIBRARY="$prefix/lib/libcrypto.a" -DOPENSSL_INCLUDE_DIR="$prefix/include" \
    -DCURL_USE_OPENSSL=ON -DUSE_APPLE_SECTRUST=OFF -DCURL_DISABLE_OPENSSL_AUTO_LOAD_CONFIG=ON \
    -DCURL_CA_FALLBACK=OFF -DCURL_CA_PATH=none -DCURL_CA_BUNDLE=none -DENABLE_THREADED_RESOLVER=ON \
    -DBUILD_CURL_EXE=OFF -DBUILD_SHARED_LIBS=OFF -DBUILD_STATIC_LIBS=ON -DBUILD_TESTING=OFF \
    -DBUILD_LIBCURL_DOCS=OFF -DBUILD_MISC_DOCS=OFF -DCURL_USE_LIBSSH2=OFF -DUSE_NGHTTP2=OFF \
    -DUSE_LIBIDN2=OFF -DCURL_USE_LIBPSL=OFF -DCURL_ZLIB=OFF -DCURL_BROTLI=OFF -DCURL_ZSTD=OFF "${disable[@]}"
cmake --build "build-$curl_src" --parallel 6 --target install
mkdir -p "$prefix/licenses"
cp "$ssl/LICENSE.txt" "$prefix/licenses/OpenSSL.txt"
cp "$curl_src/COPYING" "$prefix/licenses/curl.txt"
