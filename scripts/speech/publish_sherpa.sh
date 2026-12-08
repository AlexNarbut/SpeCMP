#!/usr/bin/env bash
# sherpa-onnx (рантайм нейросетевого голоса core/speech) — в mavenLocal: в Maven Central его нет, бинарники в git не
# кладём. Скачивает официальный релиз с GitHub, сверяет SHA-256 и раскладывает в ~/.m2 под координатами
# com.k2fsa.sherpa.onnx:<артефакт>:<версия> (см. gradle/libs.versions.toml, docs/build.md → «Общие требования»).
# Повторный запуск ничего не качает, если файлы на месте. Новая версия — VERSION и SHA-256 ниже (поле digest у ассетов
# в api.github.com/repos/k2-fsa/sherpa-onnx/releases/tags/v<версия>) и версия sherpa-onnx в libs.versions.toml.
set -euo pipefail

VERSION="2.0.3"
GROUP_PATH="com/k2fsa/sherpa/onnx"
BASE_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/v${VERSION}"
REPO="${MAVEN_LOCAL:-$HOME/.m2/repository}"

# артефакт | файл релиза | упаковка | SHA-256
ARTIFACTS=(
  "sherpa-onnx-android|sherpa-onnx-static-link-onnxruntime-${VERSION}.aar|aar|7744a3a8f08f017d59c2d8ed8d9b700345561f5abe9f4e06dc6eaef3a0b977b4"
  "sherpa-onnx-jvm|sherpa-onnx-jvm-${VERSION}.jar|jar|ad69b6a54462ba3671782617b11d35975c8d6b7c84ae11765e3a06dd0c56c0e5"
  "sherpa-onnx-jvm-native-osx-aarch64|sherpa-onnx-native-lib-osx-aarch64-${VERSION}.jar|jar|9c85930bcf081eb285a324f0f97eec63054a2a6ba7baf47408b83683add2a675"
  "sherpa-onnx-jvm-native-osx-x64|sherpa-onnx-native-lib-osx-x64-${VERSION}.jar|jar|9279efce3fe715a88197f97806a527ed7765bae8940ceba6aa82825e5ea107ef"
  "sherpa-onnx-jvm-native-win-x64|sherpa-onnx-native-lib-win-x64-${VERSION}.jar|jar|26a9072f4a47be3a73bfbbba5f25e6e8b84b24734be651de2d480ae753ae6508"
)

sha256() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | cut -d' ' -f1
  else
    shasum -a 256 "$1" | cut -d' ' -f1
  fi
}

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

for entry in "${ARTIFACTS[@]}"; do
  IFS='|' read -r artifact file packaging expected <<<"$entry"
  dir="$REPO/$GROUP_PATH/$artifact/$VERSION"
  target="$dir/$artifact-$VERSION.$packaging"
  if [[ -f "$target" && "$(sha256 "$target")" == "$expected" ]]; then
    echo "$artifact:$VERSION — уже в mavenLocal"
    continue
  fi
  echo "Скачиваю $BASE_URL/$file"
  curl -fL --retry 3 --silent --show-error -o "$work/$file" "$BASE_URL/$file"
  actual=$(sha256 "$work/$file")
  if [[ "$actual" != "$expected" ]]; then
    echo "SHA-256 $file не совпал: ожидали $expected, получили $actual" >&2
    exit 1
  fi
  mkdir -p "$dir"
  mv "$work/$file" "$target"
  cat >"$dir/$artifact-$VERSION.pom" <<POM
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.k2fsa.sherpa.onnx</groupId>
  <artifactId>$artifact</artifactId>
  <version>$VERSION</version>
  <packaging>$packaging</packaging>
  <licenses>
    <license>
      <name>Apache-2.0</name>
      <url>https://github.com/k2-fsa/sherpa-onnx/blob/v$VERSION/LICENSE</url>
    </license>
  </licenses>
</project>
POM
  echo "$artifact:$VERSION → $target"
done
