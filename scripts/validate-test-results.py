#!/usr/bin/env python3
"""Fail if Gradle did not execute a non-empty, successful JUnit test report."""

import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def main():
    root = Path(sys.argv[1] if len(sys.argv) > 1 else "build/test-results/test")
    reports = sorted(root.glob("TEST-*.xml"))
    if not reports:
        raise SystemExit("Test validation failed: no executed JUnit XML reports")

    total = 0
    for report in reports:
        suite = ET.parse(report).getroot()
        tests = int(suite.attrib.get("tests", "0"))
        failures = int(suite.attrib.get("failures", "0"))
        errors = int(suite.attrib.get("errors", "0"))
        if tests <= 0 or failures or errors:
            raise SystemExit(f"Test validation failed in {report}: {suite.attrib}")
        total += tests

    if total < 4:
        raise SystemExit(f"Test validation failed: expected at least 4 tests, found {total}")
    print(f"Validated {total} executed tests across {len(reports)} JUnit reports")


if __name__ == "__main__":
    main()
