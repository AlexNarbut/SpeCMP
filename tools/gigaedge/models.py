import hashlib
import os
import subprocess
import sys
from pathlib import Path

BASE = Path(__file__).resolve().parent
CACHE = BASE / ".cache"
REVISION = "d73a095e41605a0c943b3058d37b63e62c77fb5f"
PACKAGES = ("huggingface_hub==0.36.0", "onnx==1.23.2", "numpy")
PARTS = {"all": ("tts", "asr", "eou"), "tts": ("tts",), "asr": ("asr", "eou")}


def model_stamp(part):
    if part != "tts":
        return REVISION
    # Match the git hash-object stamp of existing offline caches.
    data = (BASE / "compact-tts.py").read_bytes()
    blob = hashlib.sha1(f"blob {len(data)}\0".encode() + data, usedforsecurity=False)
    return f"{REVISION} {blob.hexdigest()}"


def ready(part):
    root = CACHE / "models" / part
    return ((root / "model/standalone.yaml").is_file() and (root.parent / "LICENSE.txt").is_file()
            and (part != "tts" or (root / "model/compact.version").is_file())
            and (root / ".stamp").is_file() and (root / ".stamp").read_text().strip() == model_stamp(part))


def prepare(selection, force=False):
    if selection not in PARTS:
        sys.exit("GIGA_EDGE_MODELS must be all, tts or asr")
    todo = [part for part in PARTS[selection] if (force and part == "tts") or not ready(part)]
    if not todo:
        print("Speech models are ready:", *PARTS[selection])
        return
    models = CACHE / "models"
    models.mkdir(parents=True, exist_ok=True)
    env = CACHE / "env"
    scripts = env / ("Scripts" if os.name == "nt" else "bin")
    python = scripts / ("python.exe" if os.name == "nt" else "python")
    hf = scripts / ("hf.exe" if os.name == "nt" else "hf")
    stamp = env / ".packages"
    if (not stamp.is_file() or stamp.read_text().strip() != " ".join(PACKAGES)
            or not hf.is_file() or not python.is_file() or subprocess.run([python, "-c", ""]).returncode):
        subprocess.run([sys.executable, "-m", "venv", "--clear", env], check=True)
        subprocess.run([python, "-m", "pip", "install", "--quiet", "--disable-pip-version-check", *PACKAGES], check=True)
        stamp.write_text(" ".join(PACKAGES) + "\n", newline="\n")

    def download(target, pattern):
        subprocess.run([hf, "download", "ai-sage/GigaEdge-Models", "--revision", REVISION, "--quiet",
                        "--local-dir", target, "--max-workers", "4", "--include", pattern], check=True,
                       env={**os.environ, "HF_HUB_DISABLE_XET": "1", "HF_HUB_DISABLE_TELEMETRY": "1",
                            "HF_HUB_DISABLE_SYMLINKS_WARNING": "1"})

    download(models, "LICENSE.txt")
    for part in todo:
        root = models / part
        (root / ".stamp").unlink(missing_ok=True)
        print("Downloading", part, flush=True)
        if part == "tts":
            download(CACHE / "original", "tts/*")
            root.mkdir(exist_ok=True)
            subprocess.run([python, BASE / "compact-tts.py", CACHE / "original/tts/model", root / "model"], check=True)
        else:
            download(models, f"{part}/*")
        config = (root / "model/config.yaml").read_bytes()
        (root / "model/standalone.yaml").write_bytes(b"num_threads: 0\n" + config)
        (root / ".stamp").write_text(model_stamp(part) + "\n", newline="\n")
    print("Speech models are ready:", *PARTS[selection])


if __name__ == "__main__":
    prepare(os.environ.get("GIGA_EDGE_MODELS", "all"), "--force" in sys.argv[1:])
