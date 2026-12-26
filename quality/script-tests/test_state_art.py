import contextlib
import importlib.util
import io
import shutil
import tempfile
import unittest
from pathlib import Path

from support import ROOT

TOKENS = """:root {
  --p-accent-500: #2F6BFF;
  --brand-primary-default: #2F6BFF;
  --foreground-on-dark-primary-default: #0A1A3A;
  --background-page-primary: #FFFFFF;
  --background-surface-card: #FFFFFF;
  --background-surface-highlight: #00000080;
}
[data-theme="dark"] {
  --foreground-on-dark-primary-default: #F5F8FF;
  --background-page-primary: #000000;
  --background-surface-card: var(--background-page-primary);
}
"""


def load_state_art():
    spec = importlib.util.spec_from_file_location("state_art", ROOT / "scripts/state-art/state_art.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class StateArtTest(unittest.TestCase):

    def setUp(self) -> None:
        self.art = load_state_art()
        self.root = Path(tempfile.mkdtemp(prefix="state-art-test-")).resolve()
        self.addCleanup(shutil.rmtree, self.root, ignore_errors=True)
        path = self.root / self.art.TOKENS
        path.parent.mkdir(parents=True)
        path.write_text(TOKENS, encoding="utf-8")

    def scene(self, *els, **fields):
        a = self.art
        return {"s": {"title": "t", "kind": "empty", "meaning": "m", "els": [a.FLOOR, *els], **fields}}

    def errors(self, *els, **fields):
        return self.art.check_scenes(self.scene(*els, **fields))

    def run_main(self, *argv, scenes=None):
        out, err = io.StringIO(), io.StringIO()
        with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
            code = self.art.main(list(argv), self.root, scenes)
        return code, out.getvalue() + err.getvalue()

    def test_repository_scenes_pass_and_output_is_in_sync(self):
        code, out = self.run_main_repo("build", "--check")
        self.assertEqual(0, code, out)

    def run_main_repo(self, *argv):
        err = io.StringIO()
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(err):
            code = self.art.main(list(argv))
        return code, err.getvalue()

    def test_valid_scene_has_no_errors(self):
        a = self.art
        self.assertEqual([], self.errors(a.rect(30, 30, 40, 46, 4, "body"), a.line("M40 50H60", "bodyShade", 1.5)))

    def test_role_outside_set_fails(self):
        errs = self.errors(self.art.rect(30, 30, 40, 46, 4, "wood"))
        self.assertTrue(any("роль wood" in e for e in errs), errs)

    def test_stroke_width_outside_set_fails(self):
        errs = self.errors(self.art.line("M40 50H60", "bodyShade", 3))
        self.assertTrue(any("толщина 3" in e for e in errs), errs)

    def test_safe_area_accounts_for_stroke(self):
        a = self.art
        self.assertTrue(any("safe-area" in e for e in self.errors(a.rect(0, 30, 40, 40, 4, "body"))))
        self.assertTrue(any("safe-area" in e for e in self.errors(a.line("M2.5 40H50", "bodyShade", 2))))

    def test_sharp_corner_fails(self):
        a = self.art
        self.assertTrue(any("острый угол" in e for e in self.errors(a.rect(30, 30, 40, 40, 0.5, "body"))))
        self.assertTrue(any("острый угол" in e for e in self.errors(a.circle(50, 50, 0.5, "body"))))

    def test_too_many_elements_fails(self):
        a = self.art
        els = [a.circle(20 + i * 3, 40, 1, "body") for i in range(a.MAX_ELEMENTS)]
        self.assertTrue(any("элементов" in e for e in self.errors(*els)))

    def test_meaning_and_kind_are_required(self):
        a = self.art
        self.assertTrue(any("meaning" in e for e in self.errors(meaning=" ")))
        self.assertTrue(any("kind" in e for e in self.errors(kind="loading")))
        self.assertEqual([], self.errors(a.circle(50, 50, 4, "accent")))

    def test_role_on_primitive_token_fails(self):
        roles = {"body": {"light": ("v", "p-accent-500"), "dark": ("v", "brand-primary-default")}}
        errs = self.art.check_roles(self.art.parse_tokens(TOKENS), roles)
        self.assertTrue(any("не семантический" in e for e in errs), errs)

    def test_role_on_missing_token_fails(self):
        roles = {"body": {"light": ("v", "brand-nope"), "dark": ("v", "brand-primary-default")}}
        self.assertTrue(any("нет токена" in e for e in self.art.check_roles(self.art.parse_tokens(TOKENS), roles)))

    def test_dark_inherits_root_and_resolves_var(self):
        tokens = self.art.parse_tokens(TOKENS)
        self.assertEqual("#2f6bff", self.art.token_hex(tokens["dark"], "brand-primary-default"))
        self.assertEqual("#000000", self.art.token_hex(tokens["dark"], "background-surface-card"))

    def test_alpha_token_is_composited_over_page(self):
        tokens = self.art.parse_tokens(TOKENS)
        self.assertEqual("#7f7f7f", self.art.token_hex(tokens["light"], "background-surface-highlight"))

    def test_mix_in_oklab_known_values(self):
        a = self.art
        self.assertEqual("#ffffff", a.mix("#ffffff", 100, "#000000"))
        self.assertEqual("#000000", a.mix("#ffffff", 0, "#000000"))
        self.assertEqual("#636363", a.mix("#ffffff", 50, "#000000"))
        self.assertEqual("#2f6bff", a.mix("#2f6bff", 50, "#2f6bff"))

    def test_contrast_known_values(self):
        a = self.art
        self.assertAlmostEqual(21.0, a.contrast("#ffffff", "#000000"), places=2)
        self.assertAlmostEqual(1.0, a.contrast("#2f6bff", "#2f6bff"), places=2)
        self.assertAlmostEqual(4.15, a.contrast("#2f6bff", "#f3f6fb"), places=2)

    def test_css_keeps_var_and_color_mix(self):
        a = self.art
        self.assertEqual("var(--brand-primary-default)", a.css_expr(("v", "brand-primary-default")))
        self.assertEqual("color-mix(in oklab, var(--a) 32%, var(--b))", a.css_expr(("mix", "a", 32, "b")))
        css = a.css_block(a.ROLES)
        self.assertIn('[data-theme="dark"] .state-art', css)
        self.assertIn("prefers-reduced-motion", css)
        self.assertIn('[data-motion="reduce"]', css)
        self.assertNotRegex(css, r"#[0-9a-fA-F]{3,8}\b")

    def test_build_is_deterministic(self):
        self.assertEqual(self.art.render(self.root), self.art.render(self.root))

    def test_build_writes_and_check_passes(self):
        code, out = self.run_main("build")
        self.assertEqual(0, code, out)
        self.assertTrue((self.root / self.art.OUT / "svg" / "error-remote-dark.svg").exists())
        self.assertEqual(0, self.run_main("build", "--check")[0])

    def test_check_fails_on_drift_and_stale_file(self):
        self.run_main("build")
        js = self.root / self.art.OUT / "state-art.js"
        js.write_text(js.read_text(encoding="utf-8") + "// edit\n", encoding="utf-8")
        code, out = self.run_main("build", "--check")
        self.assertEqual(1, code)
        self.assertIn("state-art.js", out)
        self.run_main("build")
        (self.root / self.art.OUT / "svg" / "gone.svg").write_text("<svg/>", encoding="utf-8")
        code, out = self.run_main("build", "--check")
        self.assertEqual(1, code)
        self.assertIn("gone.svg", out)
        self.run_main("build")
        self.assertFalse((self.root / self.art.OUT / "svg" / "gone.svg").exists())

    def test_build_refuses_broken_scene(self):
        a = self.art
        broken = {"bad": {"title": "t", "kind": "empty", "meaning": "m", "els": [a.rect(30, 30, 40, 40, 4, "wood")]}}
        code, out = self.run_main("build", scenes=broken)
        self.assertEqual(1, code)
        self.assertIn("роль wood", out)
        self.assertFalse((self.root / a.OUT).exists())

    def test_anim_outside_set_fails(self):
        errs = self.errors(dict(self.art.rect(30, 30, 40, 46, 4, "body"), anim="spin"))
        self.assertTrue(any("движение spin" in e for e in errs), errs)

    def test_kotlin_is_written_and_checked(self):
        self.assertEqual(0, self.run_main("build")[0])
        kt = self.root / self.art.KOTLIN_OUT
        self.assertTrue(kt.exists())
        kt.write_text(kt.read_text(encoding="utf-8").replace("percent = 32", "percent = 33"), encoding="utf-8")
        code, out = self.run_main("build", "--check")
        self.assertEqual(1, code)
        self.assertIn("CmpStateArtScenes.kt", out)

    def test_kotlin_tints_from_theme_without_hex(self):
        a = self.art
        kt = a.build_kotlin(a.SCENES, a.ROLES)
        self.assertTrue(kt.startswith("// Сгенерировано scripts/state-art/state_art.py — не править вручную."))
        self.assertNotRegex(kt, r"#[0-9a-fA-F]{3,8}\b|0x[0-9a-fA-F]{6,8}|\bColor\(")
        self.assertIn("enum class CmpStateScene { ErrorRemote, ErrorLocal, NotFound, Empty }", kt)
        self.assertIn("StateArtRole.Body -> artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 32)", kt)
        self.assertIn("    StateArtRole.Paper -> if (dark) {\n"
                      "        artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 6)\n"
                      "    } else {\n        artToken(backgroundSurfaceCard)\n    }", kt)
        self.assertIn("StateArtAnim.Rise -> StateArtMotion(offsetY = CmpSpacing.space4.value, fade = true)", kt)

    def test_kotlin_wraps_long_paths_and_keeps_line_limit(self):
        a = self.art
        d = "".join(f"M{10 + i} 40L{11 + i} 41" for i in range(40))
        scenes = self.scene(a.line(d, "bodyShade", 1.5), dict(a.rect(30, 30, 40, 40, 4, "accent"), anim="rise", o=0.5))
        kt = a.build_kotlin(scenes, a.ROLES)
        self.assertTrue(all(len(line) <= a.KOTLIN_LINE for line in kt.splitlines()))
        self.assertIn('" +\n                "M', kt)
        joined = "".join(part.split('"')[1] for part in kt.split("StateArtElement(")[2].split("StateArtRole")[0]
                         .splitlines() if '"' in part)
        self.assertEqual(d, joined)
        self.assertIn("stroke = 1.5f,", kt)
        self.assertIn("alpha = 0.5f,", kt)
        self.assertIn("anim = StateArtAnim.Rise,", kt)

    def test_kotlin_when_with_multiline_branch_is_spaced(self):
        kt = self.art.build_kotlin(self.art.SCENES, self.art.ROLES)
        colors = kt[kt.index("stateArtColor"):kt.index("artElements")]
        self.assertIn("    }\n\n    StateArtRole.Body ->", colors)
        elements = kt[kt.index("artElements"):kt.index("private val")]
        self.assertNotIn("\n\n    CmpStateScene", elements)

    def test_css_motion_comes_from_anims(self):
        css = self.art.css_anim_rules()
        self.assertIn('.state-art [data-anim="sway"] { transform-origin: 0% 50%; ', css)
        self.assertIn("@keyframes state-art-rise { from { transform: translateY(var(--space-4)); opacity: 0; } "
                      "to { transform: none; opacity: 1; } }", css)

    def test_check_prints_contrast_report(self):
        code, out = self.run_main("check")
        self.assertEqual(0, code, out)
        self.assertIn("к странице/карточке", out)


if __name__ == "__main__":
    unittest.main()
