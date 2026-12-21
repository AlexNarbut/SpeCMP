import contextlib
import importlib.util
import io
import json
import shutil
import tempfile
import unittest
from pathlib import Path

from support import ROOT

MOCKUP = "design/features/foo/Foo.html"
TOKENS = """:root {
  --seed: #2C3639;
  --p-accent-500: #2F6BFF;
  --brand-primary-default: #2F6BFF;
  --background-surface-card: #FFFFFF;
}
[data-theme="dark"] { --background-surface-card: #000000; }
"""
SIZES = ":root { --t-paragraph2-size: 16px; --t-additional0-size: 14px; --radius-full: 9999px; --r-buttons-radius: 12px; }\n"


def load_token_lint():
    spec = importlib.util.spec_from_file_location("token_lint", ROOT / "scripts/design-lint/token_lint.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class TokenLintTest(unittest.TestCase):

    def setUp(self) -> None:
        self.root = Path(tempfile.mkdtemp(prefix="token-lint-test-")).resolve()
        self.addCleanup(shutil.rmtree, self.root, ignore_errors=True)
        self.lint = load_token_lint()
        self.lint.ROOT = self.root
        self.write("design/design-system/tokens/colors.css", TOKENS)
        self.write("design/design-system/tokens/spacing.css", SIZES)

    def write(self, rel: str, text: str) -> Path:
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        return path

    def baseline(self, data: dict) -> None:
        self.write(self.lint.BASELINE.as_posix(), json.dumps(data))

    def rules(self, text: str) -> list[str]:
        return [rule for rule, _, _ in self.lint.Linter().lint_line(text)]

    def run_main(self, *args: str) -> tuple[int, str]:
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = self.lint.main(list(args))
        return code, out.getvalue()

    def test_repository_mockups_are_within_baseline(self):
        lint = load_token_lint()
        with contextlib.redirect_stdout(io.StringIO()) as out:
            code = lint.main([])
        self.assertEqual(0, code, out.getvalue())

    def test_detects_each_rule(self):
        cases = {
            "color: #2F6BFF;": ["color"],
            "background: #fff;": ["color"],
            "border: 1px solid #0A1A3A1A;": ["color"],
            "color: rgba(255,255,255,.12);": ["color"],
            "fill: hsl(120 50% 50%);": ["color"],
            "<Icon color=\"#fff\"/>": ["color"],
            "font-size: 15px;": ["font_size"],
            "style={{ fontSize: 13 }}": ["font_size"],
            "font: 700 16px var(--font-sans);": ["font_size"],
            "font: \"500 15px/20px Roboto\"": ["font_size"],
            "border-radius: 14px;": ["radius"],
            "borderRadius: 12,": ["radius"],
            "border-top-left-radius: 8px;": ["radius"],
            "border-radius: 999px;": ["radius"],
        }
        for line, expected in cases.items():
            with self.subTest(line=line):
                self.assertEqual(expected, self.rules(line))

    def test_tokens_and_allowed_values_are_not_findings(self):
        lines = [
            "color: var(--brand-primary-default);",
            "background: var(--background-surface-card, #fff);",
            "font-size: var(--t-paragraph2-size);",
            "fontSize: 'var(--t-additional0-size)',",
            "font: inherit;",
            "font-family: Roboto; font-weight: 600;",
            "border-radius: var(--r-buttons-radius);",
            "borderRadius: \"50%\",",
            "border-radius: 0;",
            "<a href=\"#top\">",
            "&#123;",
            "// color: #fff",
            "<!-- background: #000 -->",
        ]
        for line in lines:
            with self.subTest(line=line):
                self.assertEqual([], self.rules(line))

    def test_hint_names_nearest_light_token_and_skips_palette(self):
        found = self.lint.Linter().lint_line("color: #2F6BFF; background: #FEFEFE;")
        self.assertEqual("var(--brand-primary-default)", found[0][2])
        self.assertEqual("≈ var(--background-surface-card)", found[1][2])

    def test_pill_radius_hint_is_full_radius(self):
        found = self.lint.Linter().lint_line("border-radius: 999px;")
        self.assertIn("var(--radius-full)", found[0][2])

    def test_findings_within_baseline_pass(self):
        self.write(MOCKUP, "a { color: #fff; }\nb { font-size: 13px; }\n")
        self.baseline({MOCKUP: {"color": 1, "font_size": 1}})

        code, out = self.run_main()

        self.assertEqual(0, code, out)

    def test_new_finding_over_baseline_fails(self):
        self.write(MOCKUP, "a { color: #fff; }\nb { color: #000; }\n")
        self.baseline({MOCKUP: {"color": 1}})

        code, out = self.run_main()

        self.assertEqual(1, code)
        self.assertIn(f"{MOCKUP}: color 1 → 2", out)
        self.assertIn(f"{MOCKUP}:2 — цвет #000", out)

    def test_new_file_without_baseline_fails(self):
        self.baseline({})
        self.write("design/components/forms/New.jsx", "const s = { borderRadius: 10 };\n")

        code, _ = self.run_main()

        self.assertEqual(1, code)

    def test_excluded_and_out_of_scope_files_are_not_checked(self):
        self.baseline({})
        bad = "a { color: #123456; font-size: 11px; border-radius: 3px; }\n"
        self.write("design/features/foo/support.js", bad)
        self.write("design/features/foo/offline.js", bad)
        self.write("design/features/foo/gen.js", "// GENERATED — do not edit\n" + bad)
        self.write("design/features/foo/res/nav.js", bad)
        self.write("design/features/foo/.shots/x.html", bad)
        self.write("design/features/foo/Foo.d.ts", bad)
        self.write("design/_ds_bundle.js", bad)
        self.write("design/store/Store.html", bad)
        self.write("design/design-system/kit.html", bad)

        code, out = self.run_main()

        self.assertEqual(0, code, out)
        self.assertEqual({}, self.lint.collect())

    def test_paths_limit_check_to_given_files(self):
        self.baseline({})
        self.write(MOCKUP, "a { color: #fff; }\n")
        good = self.write("design/features/foo/Good.html", "a { color: var(--brand-primary-default); }\n")

        code, _ = self.run_main(str(good.relative_to(self.root)))

        self.assertEqual(0, code)

    def test_baseline_flag_rewrites_counts(self):
        self.write(MOCKUP, "a { color: #fff; font-size: 13px; }\n")
        (self.root / self.lint.BASELINE).parent.mkdir(parents=True)

        code, _ = self.run_main("--baseline")

        self.assertEqual(0, code)
        data = json.loads((self.root / self.lint.BASELINE).read_text(encoding="utf-8"))
        self.assertEqual({MOCKUP: {"color": 1, "font_size": 1}}, data)

    def test_baseline_flag_refuses_paths(self):
        with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(SystemExit):
            self.lint.main(["--baseline", MOCKUP])


if __name__ == "__main__":
    unittest.main()
