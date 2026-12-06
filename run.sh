#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

if [ ! -f out/com/gitui/Main.class ]; then
  echo "[INFO] Not compiled yet, running ./build.sh ..."
  ./build.sh
fi

java -Dfile.encoding=UTF-8 -cp "out:lib/*" com.gitui.Main
