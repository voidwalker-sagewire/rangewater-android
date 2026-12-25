#!/usr/bin/env bash
# Only disposable CI emulators. No production package or release keys.
set -euo pipefail
apk="$1"
out="$2"
pkg=com.sagewire.rangewater.verification
runner="$pkg/androidx.test.runner.AndroidJUnitRunner"
mkdir -p "$out"
trap 'adb logcat -d -t 3000 > "$out/logcat.txt" 2>&1 || true' EXIT
python3 - "$apk" <<'PY'
from zipfile import ZipFile
import re, sys
with ZipFile(sys.argv[1]) as z:
    files = [n for n in z.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", n)]
    assert files and any(b"~~R8{" in z.read(n) for n in files), "Missing R8 marker"
PY
adb install -r "$apk"
adb shell pm list instrumentation | tee "$out/instrumentation-list.txt"
grep -F "instrumentation:$runner (target=$pkg)" "$out/instrumentation-list.txt"
adb logcat -c
adb shell am instrument -w -r -e class com.sagewire.rangewater.data.BackupDaoTest,com.sagewire.rangewater.data.DatabaseMigrationTest "$runner" | tee "$out/instrumentation.txt"
grep -F "OK (13 tests)" "$out/instrumentation.txt"
grep -F "INSTRUMENTATION_CODE: -1" "$out/instrumentation.txt"
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_RESULT: shortMsg=' "$out/instrumentation.txt"; then
    exit 1
fi
echo "All 13 optimized in-package archive and migration tests passed."
