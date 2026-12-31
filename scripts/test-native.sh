#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p target/native
xcrun swiftc -swift-version 5 -module-cache-path target/native/modules \
  -target "$(uname -m)-apple-macos14.0" native/Naqal.swift src/test/swift/BridgeSmoke.swift \
  -o target/native/BridgeSmoke
target/native/BridgeSmoke
