#!/usr/bin/env python3
"""Verify the RangeWater release's DEX and retain the exact R8 evidence."""
import hashlib
import json
import re
import sys
from pathlib import Path
from zipfile import ZipFile

bundle, mapping, evidence = map(Path, sys.argv[1:])
evidence.mkdir(parents=True, exist_ok=True)
with ZipFile(bundle) as archive:
    dex = [item for item in archive.infolist() if re.fullmatch(
        r"[^/]+/dex/classes(?:[0-9]+)?\.dex", item.filename)]
    if not dex:
        raise SystemExit("Missing DEX files")
    size = sum(item.file_size for item in dex)
    markers = [re.search(rb"~~R8\{[^\x00]+?\}", archive.read(item)) for item in dex]
    if not any(markers):
        raise SystemExit("No R8 marker found")
    metadata = "BUNDLE-METADATA/com.android.tools/r8.json"
    if metadata not in archive.namelist():
        raise SystemExit("Missing R8 statistics metadata")
    r8 = archive.read(metadata)
    json.loads(r8)
    (evidence / "r8.json").write_bytes(r8)
    dex_hashes = {item.filename: hashlib.sha256(archive.read(item)).hexdigest() for item in dex}
if not mapping.is_file() or not mapping.stat().st_size:
    raise SystemExit("Missing release mapping")
report = {
    "bundle": bundle.name,
    "sha256": hashlib.sha256(bundle.read_bytes()).hexdigest(),
    "bundle_bytes": bundle.stat().st_size,
    "dex_bytes": size,
    "dex_files": len(dex),
    "dex_sha256": dex_hashes,
    "r8_markers": [m.group().decode("utf-8", errors="replace") for m in markers if m],
    "mapping_bytes": mapping.stat().st_size,
    "mapping_sha256": hashlib.sha256(mapping.read_bytes()).hexdigest(),
    "below_dex_threshold": size < 10_000_000,
}
(evidence / "bundle-report.json").write_text(json.dumps(report, indent=2) + "\n")
print(json.dumps(report, indent=2))
print(r8.decode("utf-8"))
# Conservative guard: above the boundary, assess all three official metrics
# before approving a release instead of treating size alone as compliance.
if size >= 10_000_000:
    raise SystemExit("DEX at or above 10 MB; assess optimization, obfuscation and shrinking before release")
