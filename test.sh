#!/usr/bin/env bash
# Compiles and runs the test suite (no external libraries needed).
set -euo pipefail
cd "$(dirname "$0")"
./build.sh
rm -rf out-test
mkdir out-test
javac -d out-test -cp out $(find test -name '*.java')
# The screen tests need a display; use a virtual one when the machine has none.
if [ -z "${DISPLAY:-}" ] && command -v xvfb-run >/dev/null; then
    xvfb-run -a java -cp out:out-test com.careflow.test.TestRunner
else
    java -cp out:out-test com.careflow.test.TestRunner
fi
