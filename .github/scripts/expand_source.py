#!/usr/bin/env python3
"""Safely expand the initial DriveBridge source ZIP into the repository root."""
from pathlib import Path
from zipfile import ZipFile
import sys

if len(sys.argv) != 2:
    raise SystemExit("Usage: expand_source.py /path/to/DriveBridge.zip")

root = Path(".").resolve()
archive_path = Path(sys.argv[1]).resolve()

with ZipFile(archive_path) as archive:
    corrupt_member = archive.testzip()
    if corrupt_member:
        raise SystemExit(f"Corrupt ZIP member: {corrupt_member}")

    for info in archive.infolist():
        if info.is_dir():
            continue
        # Keep this repository's single, known build workflow.
        if info.filename == ".github/workflows/android-build.yml":
            continue

        destination = (root / info.filename).resolve()
        if destination != root and root not in destination.parents:
            raise SystemExit(f"Unsafe archive path: {info.filename}")

        archive.extract(info, root)

print("DriveBridge source expanded successfully.")
