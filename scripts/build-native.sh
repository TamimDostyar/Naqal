#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target/native
out=target/native/libNaqal.dylib
if [[ ! -f "$out" || native/Naqal.swift -nt "$out" || "$0" -nt "$out" ]]; then
  xcrun swiftc -swift-version 5 -O -emit-library -module-name NaqalBridge \
    -target "$(uname -m)-apple-macos14.0" -module-cache-path target/native/modules \
    native/Naqal.swift -o "$out"
fi
