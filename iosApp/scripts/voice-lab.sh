#!/bin/sh
set -eu
[ "$PLATFORM_NAME" = iphoneos ] || exit 0
dest="$TARGET_BUILD_DIR/$UNLOCALIZED_RESOURCES_FOLDER_PATH/GigaEdge"
voice="$SRCROOT/../tools/gigaedge"
if ! cmp -s "$voice/ort.version" "$voice/.cache/$GIGA_EDGE_LIBRARY.version"; then
    echo "error: Run tools/gigaedge/voice.sh ios to rebuild $GIGA_EDGE_LIBRARY for ONNX Runtime $(cat "$voice/ort.version")" >&2
    exit 1
fi
models="$voice/.cache/models"
if [ ! -f "$models/tts/model/compact.version" ]; then
    echo "error: The voice is not packed. Run tools/gigaedge/voice.sh ios" >&2
    exit 1
fi
parts=tts
if [ "$CONFIGURATION" = Debug ] && [ "${GIGA_EDGE_LAB:-}" = YES ]; then
    parts="tts asr eou"
fi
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
[ "$parts" != tts ] || exit 0
mkdir -p "$dest/licenses"
cp "$SRCROOT/../tools/gigaedge/.cache/tls/prefix/licenses/"*.txt "$dest/licenses/"
ca="${VOICE_LLM_CA_FILE:-$HOME/.codex/pandora-ca.pem}"
if [ -f "$ca" ]; then
    /usr/bin/openssl x509 -in "$ca" -outform pem -out "$dest/pandora.pem"
else
    echo "warning: Pandora CA missing. Voice lab AI is unavailable."
    : > "$dest/pandora.pem"
fi
