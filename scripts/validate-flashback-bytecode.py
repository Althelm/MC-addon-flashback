#!/usr/bin/env python3
"""Check the real Flashback jar's export-field writes and mod metadata."""

import json
import re
import subprocess
import sys
import zipfile
from pathlib import Path

TARGETS = (
    "com.moulberry.flashback.editor.ui.windows.StartExportWindow",
    "com.moulberry.flashback.editor.ui.windows.ExportQueueWindow",
    "com.moulberry.flashback.editor.ui.windows.ExportScreenshotWindow",
)
WRITE = re.compile(r"^\s*\d+:\s+(putstatic|putfield)\s+#\d+\s+// Field .*EXPORT_JOB", re.MULTILINE)


def fail(message):
    raise SystemExit(f"Flashback validation failed: {message}")


def main():
    jar = Path(sys.argv[1] if len(sys.argv) > 1 else "libs/flashback.jar")
    if not jar.is_file():
        fail(f"missing jar {jar}")

    with zipfile.ZipFile(jar) as archive:
        try:
            mod = json.loads(archive.read("fabric.mod.json"))
        except (KeyError, json.JSONDecodeError) as error:
            fail(f"cannot read fabric.mod.json: {error}")
    if mod.get("id") != "flashback" or mod.get("version") != "0.50.0":
        fail(f"unexpected host mod metadata: {mod.get('id')} {mod.get('version')}")
    depends = mod.get("depends", {})
    if depends.get("minecraft") != ">26.2 <26.4":
        fail(f"unexpected Minecraft range: {depends.get('minecraft')!r}")
    if depends.get("fabric-api") != ">=0.107.0":
        fail(f"unexpected Fabric API range: {depends.get('fabric-api')!r}")

    for target in TARGETS:
        result = subprocess.run(
            ["javap", "-c", "-p", "-classpath", str(jar), target],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            check=False,
        )
        if result.returncode != 0:
            fail(f"javap could not read {target}:\n{result.stdout}")
        writes = WRITE.findall(result.stdout)
        if "putstatic" not in writes:
            fail(f"{target} has no putstatic write to Flashback.EXPORT_JOB")
        if "putfield" in writes:
            fail(f"{target} unexpectedly writes Flashback.EXPORT_JOB with putfield")
        print(f"Validated {target}: {writes.count('putstatic')} static export write(s)")

    print("Validated Flashback 0.50.0 metadata for Minecraft 26.3 and Fabric API")


if __name__ == "__main__":
    main()
