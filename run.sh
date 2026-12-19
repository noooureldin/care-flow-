#!/usr/bin/env bash
# Starts CareFlow. Data is kept in ./data (created on first start, with demo data).
set -euo pipefail
cd "$(dirname "$0")"
[ -d out ] || ./build.sh
java -cp out com.careflow.app.Main "${1:-data}"
