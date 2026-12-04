#!/usr/bin/env bash
# Menjalankan tes logika inti hanya dengan JDK 21 dan Gson (tanpa Gradle/Minecraft).
# Pemakaian: scripts/test-core.sh /path/ke/gson.jar [folder-preview-gui]
set -euo pipefail
cd "$(dirname "$0")/.."
GSON="${1:?Berikan path ke gson .jar}"
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
javac --release 21 -encoding UTF-8 -cp "$GSON" -d "$OUT" \
    $(find src/main/java/dev/neonedge/core src/test/java -name '*.java')
java -Djava.awt.headless=true -cp "$OUT:$GSON:src/main/resources" dev.neonedge.test.CoreTests "${@:2}"
