import hashlib
import os
import shutil
import subprocess
import unittest

from support import RepoTestCase, isolated_env

POWERSHELL = ["powershell" if os.name == "nt" else "pwsh", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File"]


@unittest.skipUnless(os.name == "nt", "Requires cmd.exe")
class DeployBatchTest(RepoTestCase):
    scripts = ("deploy.bat", "deploy.cmd")

    def deploy(self, *args):
        return subprocess.run([str(self.repo / "deploy.bat"), *args], cwd=self.repo.parent, capture_output=True)

    def test_help_from_outside_project(self):
        result = self.deploy("--help")
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn(b"--desktop", result.stdout)

    def test_refuses_invalid_or_missing_platform(self):
        for args in ((), ("--aizip",), ("--ios",), ("--bad-flag",)):
            with self.subTest(args=args):
                self.assertNotEqual(0, self.deploy(*args).returncode)

    def test_selects_windows_voice_and_skips_android(self):
        self.write("scripts/release/prepare-deploy.ps1", "exit 0")
        self.write("tools/gigaedge/voice.cmd", "@echo %1\n@exit /b 0\n")
        self.write("scripts/release/release-all.ps1", "param([switch] $KeepExisting)\n"
                   "if (-not $KeepExisting -or $env:RELEASE_SKIP -ne 'android') { exit 1 }\n")
        result = self.deploy("--desktop", "--aizip")
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(b"desktop", result.stdout.strip())

    def test_voice_error_stops_before_gradle(self):
        self.write("scripts/release/prepare-deploy.ps1", "exit 0")
        self.write("tools/gigaedge/voice.cmd", "@exit /b 17\n")
        self.write("scripts/release/release-all.ps1", "exit 0")
        result = subprocess.run([str(self.repo / "deploy.cmd"), "--all", "--aizip"], cwd=self.repo.parent)
        self.assertEqual(17, result.returncode)


@unittest.skipUnless(os.name == "nt" or shutil.which("pwsh"), "Requires Windows or PowerShell")
class WindowsReleaseTest(RepoTestCase):
    scripts = ("scripts/release/release-all.ps1", "scripts/speech/publish_sherpa.ps1")

    def build_desktop(self, code=0):
        self.write("gradle/libs.versions.toml", 'app-versionName = "1.2.3"\napp-versionCode = "42"\n')
        command = f"@echo %* > tasks.txt\n@exit /b {code}\n" if os.name == "nt" else (
            f'#!/bin/sh\necho "$@" > tasks.txt\nexit {code}\n')
        self.write("gradlew.bat", command).chmod(0o755)
        return subprocess.run([*POWERSHELL, self.scripts[0], "-KeepExisting"], cwd=self.repo, capture_output=True,
                              env={**isolated_env(), "RELEASE_SKIP": "android"})

    def test_keeps_gradle_failure_code(self):
        self.assertEqual(37, self.build_desktop(37).returncode)

    def test_missing_installer_fails_even_with_an_old_package(self):
        self.write("build/release/1.2.3-42/previous.exe", "stale")
        self.write("desktopApp/build/compose/binaries/main/msi/app.msi", "msi")
        (self.repo / "desktopApp/build/compose/binaries/main/exe").mkdir()
        self.assertNotEqual(0, self.build_desktop().returncode)

    def test_desktop_deploy_keeps_android_artifacts(self):
        existing = self.write("build/release/1.2.3-42/previous.apk", "previous")
        for ext in ("msi", "exe"):
            self.write(f"desktopApp/build/compose/binaries/main/{ext}/app.{ext}", ext)
        result = self.build_desktop()
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertTrue(existing.exists(), "Desktop-only deploy removed another platform's package")
        self.assertEqual({"previous.apk", "app.msi", "app.exe"}, {p.name for p in existing.parent.iterdir()})
        self.assertEqual({":desktopApp:packageMsi", ":desktopApp:packageExe"},
                         set((self.repo / "tasks.txt").read_text().split()))

    def test_sherpa_accepts_only_verified_downloads(self):
        self.write("gradle/libs.versions.toml", 'sherpa-onnx = "2.0.3"\n')
        directory = "scripts/speech"
        target = self.repo / directory / "publish_sherpa.ps1"
        source = self.write("mirror/v2.0.3/runtime-2.0.3.jar", "verified")
        sha = hashlib.sha256(source.read_bytes()).hexdigest()
        self.write(f"{directory}/sherpa-artifacts.txt", f"runtime|runtime|jar|{sha}\n")
        command = [*POWERSHELL, str(target), "-Mirror", (self.repo / "mirror").as_uri()]
        env = {**isolated_env(), "MAVEN_LOCAL": str(self.repo / "local maven")}
        package = self.repo / "local maven/com/k2fsa/sherpa/onnx/runtime/2.0.3/runtime-2.0.3.jar"
        source.write_bytes(b"bad")
        failure = subprocess.run(command, cwd=self.repo, env=env, capture_output=True)
        self.assertNotEqual(0, failure.returncode)
        self.assertFalse(package.exists())
        source.write_bytes(b"verified")
        result = subprocess.run(command, cwd=self.repo, env=env, capture_output=True)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(b"verified", package.read_bytes())
        self.assertTrue(package.with_suffix(".pom").is_file())
