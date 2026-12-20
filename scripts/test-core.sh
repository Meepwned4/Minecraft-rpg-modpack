#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
mapfile -t sources < <(find src/main/java/io/github/meepwned4/rpgcore/core src/test/java -name '*.java' | sort)
if command -v javac >/dev/null; then
    javac --release 21 -d "$out" "${sources[@]}"
else
    java -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -d "$out" "${sources[@]}"
fi
java -cp "$out" io.github.meepwned4.rpgcore.core.CoreTests src/main/resources/rpg_core.rules
