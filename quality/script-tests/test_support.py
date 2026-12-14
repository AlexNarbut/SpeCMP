import os
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from support import RepoTestCase, git, isolated_env


class IsolatedRepoTest(RepoTestCase):
    def test_git_ignores_hook_repo_env(self) -> None:
        outer = Path(tempfile.mkdtemp(prefix="outer-repo-"))
        subprocess.run(["git", "init", "-q", str(outer)], check=True, env=isolated_env())
        hook_env = {"GIT_DIR": str(outer / ".git"), "GIT_WORK_TREE": str(outer),
                    "GIT_INDEX_FILE": str(outer / ".git" / "index")}
        with mock.patch.dict(os.environ, hook_env):
            sha = self.commit("base")
            self.assertEqual(sha, git(self.repo, "rev-parse", "HEAD"))
        bare = subprocess.run(["git", "-C", str(outer), "config", "--get", "core.bare"],
                              capture_output=True, text=True, env=isolated_env()).stdout.strip()
        self.assertEqual("false", bare)
        log = subprocess.run(["git", "-C", str(outer), "rev-list", "--all"], capture_output=True, text=True,
                             env=isolated_env()).stdout
        self.assertEqual("", log.strip())

    def test_script_ignores_hook_repo_env(self) -> None:
        self.write("show.sh", "#!/bin/sh\ngit rev-parse --show-toplevel\n")
        os.chmod(self.repo / "show.sh", 0o755)
        with mock.patch.dict(os.environ, {"GIT_DIR": "/nonexistent/.git", "GIT_WORK_TREE": "/nonexistent"}):
            result = self.run_script("show.sh")
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual(self.repo.resolve(), Path(result.stdout.strip()).resolve())


if __name__ == "__main__":
    unittest.main()
