#!/bin/sh
set -eu
[ "$CONFIGURATION" = Debug ] && [ "$PLATFORM_NAME" = iphoneos ] && [ "${GIGA_EDGE_LAB:-}" = YES ] || exit 0
dest="$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH/GigaEdge"
models="$SRCROOT/../tools/gigaedge/.cache/models"
case "${GIGA_EDGE_MODELS:-all}" in
    all) parts="tts asr eou" ;;
    tts) parts="tts" ;;
    asr) parts="asr eou" ;;
    *) echo "Invalid GIGA_EDGE_MODELS" >&2; exit 1 ;;
esac
stage=$(mktemp -d "$TEMP_DIR/voice-resources.XXXXXX")
trap 'rm -rf "$stage"' EXIT
for kind in $parts; do
    ln -s "$models/$kind/model" "$stage/$kind"
done
cp "$models/LICENSE.txt" "$stage/"
if [ "$parts" != tts ]; then
    cp "$SRCROOT/../tools/voice-test-backend/samples/ru_warmup.wav" "$stage/"
fi
mkdir -p "$dest"
rsync -aL --checksum --delete "$stage/" "$dest/"
mkdir -p "$dest/licenses"
cp "$SRCROOT/../tools/gigaedge/.cache/tls/prefix/licenses/"*.txt "$dest/licenses/"
ca="${VOICE_LLM_CA_FILE:-$HOME/.codex/pandora-ca.pem}"
if [ -f "$ca" ]; then
    /usr/bin/openssl x509 -in "$ca" -outform pem -out "$dest/pandora.pem"
else
    echo "warning: Pandora CA missing. Voice lab AI is unavailable."
    : > "$dest/pandora.pem"
fi
