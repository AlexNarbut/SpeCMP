#!/usr/bin/env python3
"""Provision a user-supplied gateway key in a selected SpeCMP debug build over USB."""
import argparse
import getpass
import os
from pathlib import Path
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory

PACKAGE = "ru.alarmtrade.pandoraspecialist"


def credential(from_keychain):
    if not from_keychain:
        if not sys.stdin.isatty():
            raise SystemExit("Use an interactive terminal for key entry.")
        return getpass.getpass("Pandora API key: ").strip().encode()
    if sys.platform != "darwin":
        raise SystemExit("Keychain import is available on macOS only.")
    return subprocess.check_output(
        ["/usr/bin/security", "find-generic-password", "-a", "codex", "-s", "ai.pandora.pri.litellm", "-w"],
        stderr=subprocess.DEVNULL,
    ).strip()


def provision(serial, from_keychain):
    adb = shutil.which("adb")
    if not adb:
        sdk = os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or Path.home() / "Library/Android/sdk"
        adb = str(Path(sdk) / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb"))
    devices = subprocess.check_output([adb, "devices", "-l"], text=True).splitlines()
    if not any(row.split()[:2] == [serial, "device"] and "usb:" in row for row in devices):
        raise SystemExit("Connect the selected Android device by USB and authorize debugging.")
    shell = [adb, "-s", serial, "shell", "-T"]
    result = subprocess.run(
        [*shell, f"run-as {PACKAGE} cat no_backup/voice-ai.pub"], capture_output=True,
    )
    if result.returncode or not result.stdout:
        raise SystemExit("Start the debug build with the gateway CA and wait for device key generation.")
    with TemporaryDirectory() as work:
        public = Path(work) / "voice-ai.pub"
        public.write_bytes(result.stdout)
        key = credential(from_keychain)
        if not 1 <= len(key) <= 190:
            raise SystemExit("The key must contain 1 to 190 bytes.")
        sealed = subprocess.run(
            ["openssl", "pkeyutl", "-encrypt", "-pubin", "-inkey", str(public), "-keyform", "DER",
             "-pkeyopt", "rsa_padding_mode:oaep", "-pkeyopt", "rsa_oaep_md:sha256", "-pkeyopt", "rsa_mgf1_md:sha1"],
            input=key, stdout=subprocess.PIPE, check=True,
        ).stdout
    cmd = "umask 077; cat > no_backup/voice-ai.pending && mv no_backup/voice-ai.pending no_backup/voice-ai.key"
    subprocess.run([*shell, f"run-as {PACKAGE} sh -c '{cmd}'"], input=sealed, check=True)
    check = subprocess.run(
        [*shell, f"run-as {PACKAGE} cat no_backup/voice-ai.key"], capture_output=True, check=True,
    )
    if check.stdout != sealed:
        raise SystemExit("Encrypted credential verification failed.")
    print("Encrypted key delivered and verified. Use the AI button to verify access.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="USB serial shown in adb devices -l")
    parser.add_argument("--from-mac-keychain", action="store_true", help="Use the local Mac gateway credential")
    args = parser.parse_args()
    provision(args.device, args.from_mac_keychain)
