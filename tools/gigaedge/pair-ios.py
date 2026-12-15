#!/usr/bin/env python3
"""Pair a locally built SpeCMP Debug on a wired iPhone with the Mac's Pandora credential."""
import argparse
import json
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import time
import uuid

BUNDLE = "ru.alarmtrade.specialist"
SERVICE = "ai.pandora.pri.litellm"


def wired(device):
    info = subprocess.check_output(
        ["xcrun", "devicectl", "device", "info", "details", "--device", device, "--json-output", "-"],
        stderr=subprocess.DEVNULL,
    )
    if json.loads(info)["result"]["connectionProperties"]["transportType"] != "wired":
        raise SystemExit("Connect the selected iPhone by cable.")


def copy(device, direction, source, destination):
    return subprocess.run(
        ["xcrun", "devicectl", "device", "copy", direction, "--device", device,
         "--domain-type", "appDataContainer", "--domain-identifier", BUNDLE,
         "--source", source, "--destination", destination, "--timeout", "8"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    ).returncode == 0


def receive(device, remote, local):
    deadline = time.monotonic() + 30
    while time.monotonic() < deadline:
        if copy(device, "from", remote, local) and local.is_file():
            return
        time.sleep(0.5)
    raise SystemExit("No response from SpeCMP. Check the Debug build and unlock the phone.")


def pair(device, work):
    wired(device)
    helper = work / "wrap"
    subprocess.run(["xcrun", "swiftc", Path(__file__).with_name("wrap-key.swift"), "-o", helper], check=True)
    public = work / "key.pub"
    envelope = work / "key.box"
    result = work / "result"
    session = str(uuid.uuid4()).upper()
    base = "tmp/" + session
    subprocess.run(
        ["xcrun", "devicectl", "device", "process", "launch", "--device", device, "--terminate-existing",
         "--environment-variables", json.dumps({"SPECMP_PANDORA_PAIR": session}), BUNDLE], check=True,
    )
    receive(device, base + ".pub", public)
    wired(device)
    with subprocess.Popen(
        ["/usr/bin/security", "find-generic-password", "-a", "codex", "-s", SERVICE, "-w"],
        stdout=subprocess.PIPE,
    ) as reader:
        subprocess.run([helper, public, envelope], stdin=reader.stdout, check=True)
        if reader.wait() != 0:
            raise SystemExit("Cannot read the Pandora Keychain entry.")
    wired(device)
    if not copy(device, "to", envelope, base + ".box"):
        raise SystemExit("Could not deliver the encrypted envelope.")
    receive(device, base + ".status", result)
    if result.read_bytes() != b"saved":
        raise SystemExit("The app did not confirm the Keychain write.")
    print("SpeCMP confirmed the iPhone Keychain write and read-back.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", required=True, help="Paired iPhone identifier")
    with TemporaryDirectory() as directory:
        pair(parser.parse_args().device, Path(directory))
