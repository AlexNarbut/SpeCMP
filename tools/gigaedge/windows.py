import argparse
import hashlib
import os
import re
import shutil
import ssl
import subprocess
import sys
import tarfile
import tempfile
import wave
import zipfile
from pathlib import Path

from models import BASE, CACHE, prepare

PINS = dict(line.split("=", 1) for line in (BASE / "versions.properties").read_text().splitlines())
ORT = (BASE / "ort.version").read_text().strip()
DEPS = ("audiofile", "jsoncpp", "yaml-cpp", "kissfft", "eigen")


def run(*args, **kwargs):
    subprocess.run(args, check=True, **kwargs)


def download(url, target, sha):
    def verify(path):
        with path.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != sha:
                sys.exit(f"SHA-256 mismatch: {path}")

    if target.is_file():
        verify(target)
    else:
        target.parent.mkdir(parents=True, exist_ok=True)
        with tempfile.TemporaryDirectory(dir=target.parent) as stage:
            temp = Path(stage) / target.name
            run("curl", "-fsSL", "--retry", "3", url, "-o", temp)
            verify(temp)
            temp.replace(target)
    return target


def dependency(sdk, name, url, commit):
    sources = CACHE / "sources"
    sources.mkdir(exist_ok=True)
    directory = sources / name
    git = ["git", "-c", "core.autocrlf=false"]
    if not directory.exists():
        with tempfile.TemporaryDirectory(dir=sources) as stage:
            temp = Path(stage) / name
            run(*git, "init", "-q", temp)
            run(*git, "fetch", "-q", "--depth=1", url, commit, cwd=temp)
            run(*git, "checkout", "-q", "--detach", commit, cwd=temp)
            temp.rename(directory)
    if not (directory / ".git").is_dir() or subprocess.check_output(
        [*git, "rev-parse", "HEAD"], cwd=directory, text=True
    ).strip() != commit:
        sys.exit(f"{directory} is not at the required commit {commit}")
    for patch in sorted((sdk / "tools/dependencies/patches" / name).glob("*.patch")):
        applied = subprocess.run([*git, "apply", "--reverse", "--check", patch], cwd=directory, stderr=subprocess.DEVNULL)
        if applied.returncode:
            run(*git, "apply", "--index", patch, cwd=directory)


def prepare_sdk():
    url = f"https://codeload.github.com/salute-developers/giga-edge-sdk/tar.gz/{PINS['sdk']}"
    archive = download(url, CACHE / "sdk.tar.gz", PINS["sdk_sha256"])
    sdk = CACHE / "sdk"
    if not (sdk / ".prepared").exists():
        with tempfile.TemporaryDirectory(dir=CACHE) as stage, tarfile.open(archive) as source:
            source.extractall(stage, filter="data")
            root = Path(stage) / f"giga-edge-sdk-{PINS['sdk']}"
            cmake = root / "giga_edge/modules/model/CMakeLists.txt"
            pattern = r"find_package\((boost_mp11|Protobuf) CONFIG REQUIRED\)"
            cmake.write_text(re.sub(pattern, "", cmake.read_text(encoding="utf-8")), encoding="utf-8")
            (root / ".prepared").touch()
            root.rename(sdk)
    # The verified SDK defines the exact commits in its download script. Read only the five pinned entries.
    manifest = (sdk / "tools/scripts/download_dependencies.sh").read_text(encoding="utf-8")
    for name in DEPS:
        entry = re.search(rf"\bfetch {name} pinned (\S+) ([a-f0-9]{{40}}) ;;", manifest)
        if not entry:
            sys.exit(f"No pinned SDK dependency: {name}")
        dependency(sdk, name, entry[1].replace("$GH/", "https://github.com/"), entry[2])


def prepare_ort(prefix, abi=None):
    def archive(repo, filename, key):
        url = f"https://github.com/{repo}/releases/download/v{ORT}/{filename}"
        return download(url, CACHE / "ort-downloads" / filename, PINS[f"ort_{key}_sha256"])

    include = prefix / "include/onnxruntime"
    lib = prefix / "lib"
    for folder in (include, lib):
        folder.mkdir(parents=True, exist_ok=True)
    if abi:
        # The Android distribution of 1.28.2 bundles API 26 instead of API 28.
        headers = archive("microsoft/onnxruntime", f"onnxruntime-linux-aarch64-{ORT}.tgz", "linux_aarch64")
        with tarfile.open(headers) as source:
            for entry in source:
                if entry.isfile() and "/include/" in entry.name:
                    path = include / entry.name.split("/include/")[1]
                    path.parent.mkdir(parents=True, exist_ok=True)
                    path.write_bytes(source.extractfile(entry).read())
        runtime = archive("csukuangfj/onnxruntime-libs", f"onnxruntime-android-{ORT}.zip", "android")
        with zipfile.ZipFile(runtime) as source:
            (lib / "libonnxruntime.so").write_bytes(source.read(f"jni/{abi}/libonnxruntime.so"))
    else:
        name = f"onnxruntime-win-x64-{ORT}"
        with zipfile.ZipFile(archive("microsoft/onnxruntime", name + ".zip", "windows_x64")) as source:
            for member in source.namelist():
                if member.startswith(name + "/include/") and not member.endswith("/"):
                    (include / Path(member).name).write_bytes(source.read(member))
            for file in ("onnxruntime.dll", "onnxruntime.lib"):
                (lib / file).write_bytes(source.read(f"{name}/lib/{file}"))
    api = ORT.split(".")[1]
    header = (include / "onnxruntime_c_api.h").read_text(encoding="utf-8")
    if not re.search(rf"(?m)^#define\s+ORT_API_VERSION\s+{api}\s*$", header):
        sys.exit(f"Expected ONNX Runtime API {api} in {include}")


def build(prefix, deps, native, target, options, abi=None):
    prepare_ort(prefix, abi)
    cmake = ["cmake", "-G", "Ninja", "-DCMAKE_BUILD_TYPE=Release", *options]
    run(*cmake, "-S", "sdk/tools/dependencies", "-B", deps, "-DBUILD_COMMON_DEPS=OFF",
        "-DSDK_DEPS=" + ";".join(DEPS), "-DDEPS_SOURCE_DIR=" + (CACHE / "sources").as_posix(),
        "-DCMAKE_INSTALL_PREFIX=" + prefix.as_posix(), cwd=CACHE)
    run("cmake", "--build", deps, "--parallel", "3", cwd=CACHE, env={**os.environ, "CMAKE_BUILD_PARALLEL_LEVEL": "4"})
    run(*cmake, "-S", BASE, "-B", native, "-DCMAKE_PREFIX_PATH=" + prefix.as_posix(), cwd=CACHE)
    run("cmake", "--build", native, "--parallel", os.getenv("VOICE_BUILD_JOBS", "5"), "--target", target, cwd=CACHE)


def find_ndk():
    if os.environ.get("ANDROID_NDK_HOME"):
        ndk = Path(os.environ["ANDROID_NDK_HOME"])
    else:
        root = Path(os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or "") / "ndk"
        ndk = root / "27.0.12077973"
        if not ndk.exists() and root.is_dir():
            versions = {tuple(map(int, d.name.split("."))): d for d in root.iterdir()
                        if d.is_dir() and re.fullmatch(r"\d+(?:\.\d+)+", d.name)}
            if versions and max(versions)[0] >= 27:
                ndk = versions[max(versions)]
    if not (ndk / "build/cmake/android.toolchain.cmake").is_file():
        sys.exit("Install NDK 27+ and set ANDROID_NDK_HOME")
    return ndk


def android(ndk, abi, selection):
    prefix = CACHE / f"android-prefix-{abi}"
    native = CACHE / f"android-native-{abi}"
    build(prefix, f"android-deps-{abi}", native, "specmp_voice", [
        "-DCMAKE_TOOLCHAIN_FILE=" + (ndk / "build/cmake/android.toolchain.cmake").as_posix(),
        f"-DANDROID_ABI={abi}", "-DANDROID_PLATFORM=android-24", "-DANDROID_STL=c++_static",
        "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON", "-DCMAKE_FIND_ROOT_PATH_MODE_PACKAGE=BOTH",
        "-DCMAKE_FIND_ROOT_PATH_MODE_INCLUDE=BOTH", "-DCMAKE_FIND_ROOT_PATH_MODE_LIBRARY=BOTH",
    ], abi=abi)
    out = CACHE / "android" / ORT / "jniLibs" / abi
    out.mkdir(parents=True, exist_ok=True)
    shutil.copy2(prefix / "lib/libonnxruntime.so", out)
    strip = next((ndk / "toolchains/llvm/prebuilt").glob("*/bin/llvm-strip*"), None)
    if not strip:
        sys.exit(f"Missing llvm-strip in {ndk}")
    run(strip, "--strip-unneeded", native / "libspecmp_voice.so", "-o", out / "libspecmp_voice.so")
    assets = CACHE / "android/assets"
    assets.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=assets) as temp:
        stage = Path(temp) / "GigaEdge"
        stage.mkdir()
        if selection == "all":
            for part in ("asr", "eou"):
                shutil.copytree(CACHE / "models" / part / "model", stage / part)
            with wave.open(str(BASE / "../voice-test-backend/samples/ru_warmup.wav")) as sample:
                if (sample.getnchannels(), sample.getsampwidth(), sample.getframerate()) != (1, 2, 16000):
                    sys.exit("Expected mono PCM16 16 kHz")
                (stage / "ru_warmup.pcm").write_bytes(sample.readframes(sample.getnframes()))
        ca = Path(os.getenv("VOICE_LLM_CA_FILE") or Path.home() / ".codex/pandora-ca.pem")
        if ca.is_file():
            cert = ssl.PEM_cert_to_DER_cert(ca.read_text(encoding="ascii"))
            (stage / "pandora.pem").write_text(ssl.DER_cert_to_PEM_cert(cert), encoding="ascii")
        destination = assets / "GigaEdge"
        old = Path(temp) / "old"
        if destination.exists():
            destination.rename(old)
        try:
            stage.rename(destination)
        except OSError:
            if old.exists():
                old.rename(destination)
            raise


def main():
    parser = argparse.ArgumentParser(prog="voice.cmd")
    parser.add_argument("command", nargs="?", default="desktop", choices=["desktop", "android", "all", "models", "check"])
    parser.add_argument("--force", action="store_true")
    parser.add_argument("--lab", action="store_true")
    args = parser.parse_args()
    mobile = args.command in ("android", "all")
    desktop = args.command in ("desktop", "all")
    selection = "all" if args.lab else os.getenv("GIGA_EDGE_MODELS", "tts")
    if mobile and selection == "asr":
        selection = "all"
    abi = os.getenv("GIGA_EDGE_ABI", "arm64-v8a")
    if mobile and abi not in ("arm64-v8a", "x86_64"):
        sys.exit("Use arm64-v8a or x86_64")
    if mobile:
        ndk = find_ndk()
    if desktop or mobile:
        for tool in ("git", "curl", "cmake", "ninja"):
            if not shutil.which(tool):
                sys.exit(f"Missing tool: {tool}")
    if args.command != "check":
        prepare(selection, args.force)
    if desktop or mobile:
        prepare_sdk()
    if desktop:
        build(CACHE / "prefix", "deps", "native", "voice-worker", ["-DTARGET_OS=windows_x64"])
    if desktop or args.command == "check":
        run(sys.executable, "check.py", selection, cwd=BASE)
    if mobile:
        android(ndk, abi, selection)


if __name__ == "__main__":
    try:
        main()
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)
    except OSError as error:
        sys.exit(str(error))
