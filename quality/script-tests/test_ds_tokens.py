import contextlib
import importlib.util
import io
import shutil
import tempfile
import unittest
from pathlib import Path

from support import ROOT


def load_generator():
    spec = importlib.util.spec_from_file_location("ds_tokens", ROOT / "scripts/ds-tokens/generate.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


M3 = "\n".join(f"  --{r}: #000000;" for r in load_generator().M3_ROLES)


def colors(root: str, dark: str = "") -> str:
    return f":root {{\n{M3}\n{root}\n}}\n[data-theme=\"dark\"] {{\n{dark}\n}}\n"


class DsTokensTest(unittest.TestCase):

    def setUp(self) -> None:
        self.gen = load_generator()

    def test_repository_tokens_are_in_sync_with_css(self):
        with contextlib.redirect_stderr(io.StringIO()) as err:
            code = self.gen.main(["--check"])
        self.assertEqual(0, code, err.getvalue())

    def test_resolves_alias_chain_and_alpha(self):
        out = self.gen.gen_colors(colors("  --brand-primary-default: #2F6BFF33;\n  --border-focus: var(--brand-primary-default);"))
        self.assertIn("borderFocus = Color(0x332F6BFF)", out)

    def test_dark_overrides_root_and_aliases_resolve_in_dark_scope(self):
        css = colors("  --border-light: #111111;\n  --border-focus: var(--border-light);", "  --border-light: #222222;")
        out = self.gen.gen_colors(css)
        dark = out[out.index("DarkCmpColors"):]
        self.assertIn("borderFocus = Color(0xFF222222)", dark)

    def test_color_mix_is_computed(self):
        css = colors("  --background-surface-card: color-mix(in srgb, #FFFFFF 50%, #000000);")
        self.assertIn("backgroundSurfaceCard = Color(0xFF808080)", self.gen.gen_colors(css))

    def test_three_digit_hex(self):
        self.assertIn("staticBlack = Color(0xFF000000)", self.gen.gen_colors(colors("  --static-black: #000;")))

    def test_rating_tokens_are_semantic_fields(self):
        out = self.gen.gen_colors(colors("  --rating-default: #B87900;", "  --rating-default: #FFBE3D;"))
        self.assertIn("val ratingDefault: Color", out)
        self.assertIn("ratingDefault = Color(0xFFFFBE3D)", out[out.index("DarkCmpColors"):])

    def test_m3_aliases_are_not_semantic_fields(self):
        out = self.gen.gen_colors(colors("  --border-light: #111111;"))
        self.assertNotIn("val primary:", out)
        self.assertIn("val borderLight: Color", out)

    def test_missing_m3_role_fails(self):
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_colors(':root { --primary: #000; }\n[data-theme="dark"] { }')

    def test_alias_cycle_fails(self):
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_colors(colors("  --border-light: var(--border-focus);\n  --border-focus: var(--border-light);"))

    def test_unknown_reference_fails(self):
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_colors(colors("  --border-light: var(--nope);"))

    def type_css(self, extra: str = "", mono_font: bool = True) -> str:
        styles = "\n".join(f"  --t-{s}-size: 10px; --t-{s}-line: 12px;" for s in self.gen.TYPE_STYLES)
        roles = "\n".join(f"  --{r}-size: var(--t-title1-size);" for r in self.gen.M3_TYPE_ROLES)
        font = '  --font-mono: "Roboto Mono", monospace;' if mono_font else ""
        return f":root {{\n{font}\n{styles}\n{roles}\n{extra}\n}}"

    def test_mono_styles_are_medium_and_monospace(self):
        out = self.gen.gen_type(self.type_css())
        self.assertIn("val mono1 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Medium, mono = true)", out)
        self.assertIn("val mono2 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Medium, mono = true)", out)
        self.assertIn("val paragraph1 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Medium)\n", out)
        self.assertIn("val title1 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Bold)\n", out)

    def test_style_weight_overrides_default(self):
        out = self.gen.gen_type(self.type_css("  --weight-bold: 700;\n  --t-mono0-weight: var(--weight-bold);"))
        self.assertIn("val mono0 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Bold, mono = true)", out)
        self.assertIn("val mono1 = CmpTypeSpec(10.sp, 12.sp, FontWeight.Medium, mono = true)", out)

    def test_style_weight_must_be_known(self):
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_type(self.type_css("  --t-mono0-weight: 600;"))

    def test_mono_styles_need_mono_font(self):
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_type(self.type_css(mono_font=False))

    def test_missing_mono_size_fails(self):
        css = self.type_css().replace("--t-mono2-size: 10px;", "")
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_type(css)

    def test_type_alias_must_point_to_scale(self):
        styles = "\n".join(f"  --t-{s}-size: 10px; --t-{s}-line: 12px;" for s in self.gen.TYPE_STYLES)
        styles += '\n  --font-mono: "Roboto Mono", monospace;'
        roles = "\n".join(f"  --{r}-size: var(--t-title1-size);" for r in self.gen.M3_TYPE_ROLES)
        self.assertIn('"titleLarge" to CmpTypeScale.title1', self.gen.gen_type(f":root {{\n{styles}\n{roles}\n}}"))
        broken = roles.replace("var(--t-title1-size)", "15px", 1)
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_type(f":root {{\n{styles}\n{broken}\n}}")

    def test_media_query_gives_medium_screen_padding(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        css = css.replace("--screen-padding-h: 32px", "--screen-padding-h: 40px")
        self.assertIn("screenPaddingHMedium: Dp = 40.dp", self.gen.gen_dimens(css))

    def test_icon_sizes_include_extra_small_and_skip_legacy_icon_size(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        size = self.gen.gen_dimens(css)
        size = size[size.index("object CmpSize"):size.index("object CmpBlur")]
        self.assertIn("    val iconXs: Dp = 12.dp", size)
        self.assertLess(size.index("iconXs"), size.index("iconS:"))
        self.assertIn("    val iconXxl: Dp = 56.dp", size)
        self.assertNotIn("iconSize", size)

    def test_tab_min_width_is_size_token(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        css = css.replace("--tab-min-width: 88px", "--tab-min-width: 96px")
        size = self.gen.gen_dimens(css)
        size = size[size.index("object CmpSize"):size.index("object CmpBlur")]
        self.assertIn("    val tabMinWidth: Dp = 96.dp", size)

    def test_state_max_width_is_size_token(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        css = css.replace("--state-max-width: 420px", "--state-max-width: 440px")
        size = self.gen.gen_dimens(css)
        size = size[size.index("object CmpSize"):size.index("object CmpBlur")]
        self.assertIn("    val stateMaxWidth: Dp = 440.dp", size)

    def test_motion_duration_without_easing_is_constant_only(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        css = css.replace("--motion-state-hold: 600ms", "--motion-state-hold: 700ms")
        motion = self.gen.gen_dimens(css)
        motion = motion[motion.index("object CmpMotion"):]
        self.assertIn("    const val STATE_HOLD_MS: Int = 700", motion)
        self.assertNotIn("stateHoldEasing", motion)
        self.assertIn("    val standardEasing: CubicBezierEasing", motion)
        with self.assertRaises(self.gen.TokenError):
            self.gen.gen_dimens(css.replace("--motion-state-hold: 700ms", "--motion-state-hold: 0.7s"))

    def test_radius_reads_theme_and_holder_keeps_css_defaults(self):
        css = (ROOT / "design/design-system/tokens/spacing.css").read_text(encoding="utf-8")
        css = css.replace("--r-buttons-radius: 12px", "--r-buttons-radius: 10px")
        out = self.gen.gen_dimens(css)
        radius = out[out.index("object CmpRadius"):out.index("data class CmpRadii")]
        self.assertIn("    val buttons: Dp\n        @Composable @ReadOnlyComposable\n"
                      "        get() = LocalCmpRadii.current.buttons", radius)
        self.assertNotIn(".dp", radius)
        holder = out[out.index("data class CmpRadii"):]
        self.assertIn("    val buttons: Dp = 10.dp,", holder)
        self.assertIn("internal val LocalCmpRadii = staticCompositionLocalOf { CmpRadii() }", holder)
        spacing = out[out.index("object CmpSpacing"):out.index("object CmpRadius")]
        self.assertNotIn("@Composable", spacing)

    def test_check_mode_detects_stale_file(self):
        tmp = Path(tempfile.mkdtemp(prefix="ds-tokens-test-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        shutil.copytree(ROOT / "design/design-system/tokens", tmp / "design/design-system/tokens")
        self.gen.ROOT = tmp
        with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(1, self.gen.main(["--check"]))
            self.assertEqual(0, self.gen.main([]))
            self.assertEqual(0, self.gen.main(["--check"]))
            css = tmp / "design/design-system/tokens/colors.css"
            css.write_text(css.read_text(encoding="utf-8").replace("#2F6BFF", "#2F6BFE"), encoding="utf-8")
            self.assertEqual(1, self.gen.main(["--check"]))


if __name__ == "__main__":
    unittest.main()
