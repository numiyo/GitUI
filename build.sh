#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "[ERROR] javac not found. Please install JDK 8+."
  exit 1
fi

mkdir -p out
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -source 1.8 -target 1.8 -cp "lib/*" -d out @sources.txt
rm -f sources.txt

echo "[OK] Build finished, classes are in out/"
echo "[OK] Run ./run.sh to start GitUI"
