#!/usr/bin/env bash
# sherpa-onnx (рантайм нейросетевого голоса core/speech) — в mavenLocal: в Maven Central его нет, бинарники в git не
# кладём. Скачивает официальный релиз с GitHub, сверяет SHA-256 и раскладывает в ~/.m2 под координатами
# com.k2fsa.sherpa.onnx:<артефакт>:<версия> (см. gradle/libs.versions.toml, docs/build.md → «Общие требования»).
# Для обновления меняются версия в libs.versions.toml и SHA-256 в sherpa-artifacts.txt (digest релиза на GitHub).
set -euo pipefail

dir_script="$(cd "$(dirname "$0")" && pwd)"
VERSION=$(sed -nE 's/^sherpa-onnx = "([^"]+)".*/\1/p' "$dir_script/../../gradle/libs.versions.toml")
[[ -n "$VERSION" ]] || { echo "Missing sherpa-onnx version" >&2; exit 1; }
GROUP_PATH="com/k2fsa/sherpa/onnx"
BASE_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/v${VERSION}"
REPO="${MAVEN_LOCAL:-$HOME/.m2/repository}"

sha256() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | cut -d' ' -f1
  else
    shasum -a 256 "$1" | cut -d' ' -f1
  fi
}

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

while IFS='|' read -r artifact name packaging expected; do
  file="$name-$VERSION.$packaging"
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
done < "$dir_script/sherpa-artifacts.txt"
