#!/usr/bin/env bash
# Runs only in candidate CI's disposable emulator, using its own debug key.
set -euo pipefail
apk="${1:-app/build/outputs/apk/release/app-release.apk}"
test -f "$apk"
package=com.sagewire.rangewater
out="${2:-app/build/outputs/optimization-smoke}"
mkdir -p "$out"
adb install -r "$apk"
adb shell am force-stop "$package"
adb logcat -c
adb shell am start -W -n "$package/.MainActivity" | tee "$out/launch.txt"
grep -q 'Status: ok' "$out/launch.txt"
sleep 10
adb shell pidof "$package" | tee "$out/pid.txt"
test -s "$out/pid.txt"
adb logcat -d -s AndroidRuntime:E > "$out/android-runtime.txt"
if grep -q "Process: $package," "$out/android-runtime.txt"; then
  cat "$out/android-runtime.txt"
  exit 1
fi
python3 - "$apk" "$out" <<'PY'
import hashlib
import json
import re
import sys
from pathlib import Path
from zipfile import ZipFile
apk, out = map(Path, sys.argv[1:])
with ZipFile(apk) as z:
    entries = [n for n in z.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", n)]
    assert entries and any(b"~~R8{" in z.read(n) for n in entries)
    report = {n: hashlib.sha256(z.read(n)).hexdigest() for n in entries}
(out / "tested-apk-dex-sha256.json").write_text(json.dumps(report, indent=2) + "\n")
PY
