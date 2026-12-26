#!/usr/bin/env python3
"""Run the real client and stop it after verifying addon initialization."""

import os
import re
import signal
import subprocess
import sys
import time
from pathlib import Path

MARKER = "Flashback Cinematic Tools initialized"
SELF_TEST_MARKER = "Flashback Cinematic Tools orbit roll self-test passed"
FATAL = re.compile(
    r"ERROR.*(?:mixin|Mixin|flashback_cinematic)"
    r"|Error applying mixin|Failed to apply mixin"
    r"|Exception in thread \"main\"|NoClassDefFoundError"
)


def stop_process_group(process):
    if process.poll() is not None:
        return
    try:
        os.killpg(process.pid, signal.SIGTERM)
    except ProcessLookupError:
        return
    try:
        process.wait(timeout=10)
    except subprocess.TimeoutExpired:
        try:
            os.killpg(process.pid, signal.SIGKILL)
        except ProcessLookupError:
            pass
        process.wait(timeout=10)


def main():
    log_path = Path("ci-runtime.log")
    command = ["xvfb-run", "-a", "./gradlew", "runClientProduction", "--no-daemon", "--stacktrace"]
    try:
        with log_path.open("w") as log:
            process = subprocess.Popen(
                command,
                stdout=log,
                stderr=subprocess.STDOUT,
                start_new_session=True,
                env=dict(os.environ, FLASHBACK_CINEMATIC_SMOKE_TEST="1"),
            )
    except OSError as error:
        print(f"Could not start client smoke test: {error}", file=sys.stderr)
        return 1

    deadline = time.monotonic() + 180
    initialized_at = None
    failure = None
    try:
        while time.monotonic() < deadline:
            text = log_path.read_text(errors="replace")
            fatal = FATAL.search(text)
            if fatal:
                failure = f"client log contains a fatal addon/mixin error: {fatal.group(0)}"
                break
            if MARKER in text and initialized_at is None:
                initialized_at = time.monotonic()
            if initialized_at is not None and time.monotonic() - initialized_at >= 5:
                break
            if process.poll() is not None:
                if initialized_at is None:
                    failure = f"client exited with status {process.returncode} before addon initialization"
                else:
                    failure = f"client exited with status {process.returncode} during the smoke test"
                break
            time.sleep(1)
        else:
            failure = "client did not initialize within 180 seconds"
    finally:
        stop_process_group(process)

    text = log_path.read_text(errors="replace")
    print(text)
    if failure:
        print(f"Runtime validation failed: {failure}", file=sys.stderr)
        return 1
    if initialized_at is None:
        print("Runtime validation failed: initialization marker was not found", file=sys.stderr)
        return 1
    if SELF_TEST_MARKER not in text:
        print("Runtime validation failed: orbit roll self-test marker was not found", file=sys.stderr)
        return 1
    print("Runtime validation passed: the real client loaded the addon and verified native orbit roll")
    return 0


if __name__ == "__main__":
    sys.exit(main())
