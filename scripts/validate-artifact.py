#!/usr/bin/env python3
"""Validate the actual mod jar produced by Gradle, not a source-tree substitute."""

import json
import sys
import zipfile
from pathlib import Path


def fail(message):
    raise SystemExit(f"Artifact validation failed: {message}")


def main():
    root = Path(sys.argv[1] if len(sys.argv) > 1 else "build/libs")
    candidates = []
    for jar in sorted(root.glob("*.jar")):
        if jar.name.endswith(("-sources.jar", "-javadoc.jar")):
            continue
        try:
            with zipfile.ZipFile(jar) as archive:
                if "fabric.mod.json" in archive.namelist():
                    candidates.append(jar)
        except zipfile.BadZipFile as error:
            fail(f"{jar} is not a readable jar: {error}")

    if len(candidates) != 1:
        fail(f"expected one mod jar with fabric.mod.json, found {len(candidates)}")

    jar = candidates[0]
    with zipfile.ZipFile(jar) as archive:
        bad_entry = archive.testzip()
        if bad_entry:
            fail(f"CRC failure in {bad_entry}")
        names = set(archive.namelist())
        mod = json.loads(archive.read("fabric.mod.json"))
        if mod.get("id") != "flashback_cinematic":
            fail("unexpected mod id")
        if not mod.get("version") or "${version}" in mod["version"]:
            fail("mod version was not expanded")

        mixin_name = "flashback-cinematic.mixins.json"
        if mixin_name not in names:
            fail(f"missing {mixin_name}")
        mixins = json.loads(archive.read(mixin_name))
        package = mixins.get("package", "")
        mixin_classes = mixins.get("client", []) + mixins.get("mixins", []) + mixins.get("server", [])
        if not mixin_classes:
            fail("mixin config lists no classes")
        for mixin in mixin_classes:
            entry = f"{package.replace('.', '/')}/{mixin.replace('.', '/')}.class"
            if entry not in names:
                fail(f"missing mixin class {entry}")

        for entrypoint in mod.get("entrypoints", {}).get("client", []):
            class_entry = entrypoint.replace(".", "/") + ".class"
            if class_entry not in names:
                fail(f"missing client entrypoint {class_entry}")

        for name in sorted(names):
            if not name.endswith(".class"):
                continue
            data = archive.read(name)
            if len(data) < 8 or data[:4] != b"\xca\xfe\xba\xbe":
                fail(f"invalid class file {name}")
            major = int.from_bytes(data[6:8], "big")
            if major != 69:
                fail(f"{name} has class version {major}, expected Java 25 (69)")

        depends = mod.get("depends", {})
        expected_depends = {
            "fabric-api": ">=0.170.0 <0.171.0",
            "flashback": ">=0.50.0 <0.51.0",
        }
        for dependency, expected_range in expected_depends.items():
            if depends.get(dependency) != expected_range:
                fail(f"unexpected {dependency} range: {depends.get(dependency)!r}")

        forbidden = [name for name in names if name.startswith("libs/") or "flashback-0." in name]
        if forbidden:
            fail(f"host Flashback dependency was bundled: {forbidden[:3]}")

        for language in ("en_us", "ru_ru"):
            path = f"assets/flashback_cinematic/lang/{language}.json"
            if path not in names:
                fail(f"missing translation file {path}")
            json.loads(archive.read(path))

    print(f"Validated {jar}: mod metadata, mixins, translations, and Java 25 classes")


if __name__ == "__main__":
    main()
