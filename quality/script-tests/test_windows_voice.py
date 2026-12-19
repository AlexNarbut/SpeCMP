import os
import shutil
import subprocess
import sys
import unittest

from support import ROOT, RepoTestCase, git, isolated_env


class WindowsVoiceTest(RepoTestCase):
    scripts = tuple(f"tools/gigaedge/{name}" for name in (
        "windows.py", "models.py", "compact-tts.py", "ort.version", "versions.properties"))

    def setUp(self):
        super().setUp()
        self.voice = self.repo / "tools/gigaedge"
        self.cache = self.voice / ".cache"
        self.cache.mkdir()
        self.env = {**isolated_env(), "PATH": "", "PYTHON": sys.executable, "GIGA_EDGE_MODELS": "tts",
                    "PIP_NO_INDEX": "1", "HF_HUB_OFFLINE": "1"}

    def voice_command(self, *args):
        return subprocess.run([sys.executable, str(self.voice / "windows.py"), *args],
                              cwd=self.repo, capture_output=True, env=self.env)

    def test_offline_models_with_no_shell(self):
        packer = git(self.repo, "hash-object", "--no-filters", "tools/gigaedge/compact-tts.py")
        base = "tools/gigaedge/.cache/models"
        self.write(f"{base}/LICENSE.txt", "license")
        self.write(f"{base}/tts/model/standalone.yaml", "num_threads: 0")
        self.write(f"{base}/tts/model/compact.version", "1")
        self.write(f"{base}/tts/.stamp", f"d73a095e41605a0c943b3058d37b63e62c77fb5f {packer}\n")
        result = self.voice_command("models")
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertFalse((self.cache / "env").exists())

    def test_rejects_bad_abi_before_downloading(self):
        self.env["GIGA_EDGE_ABI"] = "x86"
        result = self.voice_command("android")
        self.assertNotEqual(0, result.returncode)
        self.assertIn(b"arm64-v8a", result.stderr)
        self.assertEqual([], list(self.cache.iterdir()))

    @unittest.skipUnless(os.name == "nt" or shutil.which("pwsh"), "Requires Windows or PowerShell")
    def test_voice_help_needs_no_developer_tools(self):
        script = ROOT / "tools/gigaedge/voice.ps1"
        shell = "powershell" if os.name == "nt" else "pwsh"
        result = subprocess.run([shell, "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(script), "--help"],
                                cwd=self.repo, capture_output=True)
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn(b"--lab", result.stdout)
