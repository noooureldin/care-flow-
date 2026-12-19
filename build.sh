#!/usr/bin/env bash
# Compiles the application into ./out (needs JDK 17 or newer; developed on JDK 21).
set -euo pipefail
cd "$(dirname "$0")"
rm -rf out
mkdir out
javac -d out $(find src -name '*.java')
# bundled resources (fonts) live next to the code that loads them
(cd src && find . -type f ! -name '*.java' -exec cp --parents {} ../out \;)
echo "Build finished: ./out"
