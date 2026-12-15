import contextlib
import importlib.util
import io
import json
import tempfile
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True


def load(name):
    spec = importlib.util.spec_from_file_location(f"icon_design_{name}", HERE / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


tk = load("to_kotlin")
pv = load("preview")


def paths(svg):
    return [tk.format_segs(s) for s in tk.to_paths(svg)[0]]


class ConvertTest(unittest.TestCase):

    def test_circle_becomes_two_arcs(self):
        self.assertEqual(["M10,12A2,2 0 1,0 14,12A2,2 0 1,0 10,12Z"], paths('<circle cx="12" cy="12" r="2"/>'))

    def test_ellipse_keeps_both_radii(self):
        self.assertEqual(["M9,12A3,1.5 0 1,0 15,12A3,1.5 0 1,0 9,12Z"],
                         paths('<ellipse cx="12" cy="12" rx="3" ry="1.5"/>'))

    def test_rect_with_rx_gets_rounded_corners(self):
        self.assertEqual(["M5,4H19A1,1 0 0,1 20,5V19A1,1 0 0,1 19,20H5A1,1 0 0,1 4,19V5A1,1 0 0,1 5,4Z"],
                         paths('<rect x="4" y="4" width="16" height="16" rx="1"/>'))

    def test_rect_radii_are_clamped_per_axis_like_svg(self):
        self.assertEqual(["M4,2A2,5 0 0,1 6,7A2,5 0 0,1 4,12A2,5 0 0,1 2,7A2,5 0 0,1 4,2Z"],
                         paths('<rect x="2" y="2" width="4" height="10" rx="5"/>'))

    def test_plain_rect_line_polyline_polygon(self):
        self.assertEqual(["M2,3H6V5H2Z"], paths('<rect x="2" y="3" width="4" height="2"/>'))
        self.assertEqual(["M2.5,12L21.5,12"], paths('<line x1="2.5" y1="12" x2="21.5" y2="12"/>'))
        self.assertEqual(["M4,4L8,8L12,4"], paths('<polyline points="4,4 8,8 12,4"/>'))
        self.assertEqual(["M4,4L8,8L12,4Z"], paths('<polygon points="4 4 8 8 12 4"/>'))

    def test_relative_path_with_packed_arc_flags_is_absolutized(self):
        self.assertEqual(["M3,3L5,5H8V10A2,2 0 0,1 10,12C11,12 12,13 12,14Z"],
                         paths('<path d="M3 3l2 2h3v5a2 2 0 012 2c1 0 2 1 2 2z"/>'))

    def test_implicit_lineto_after_moveto(self):
        self.assertEqual(["M1,1L2,2L3,1"], paths('<path d="m1 1 1 1 1-1"/>'))

    def test_translate_is_applied_to_coordinates(self):
        self.assertEqual(["M3,2L5,4"], paths('<g transform="translate(2 1)"><line x1="1" y1="1" x2="3" y2="3"/></g>'))

    def test_rotate_turns_h_into_l_and_rotates_arcs(self):
        out = paths('<path transform="rotate(90 12 12)" d="M4 12H20"/>')
        self.assertEqual(["M12,4L12,20"], out)
        arc = paths('<circle transform="rotate(90 12 12)" cx="12" cy="8" r="2"/>')[0]
        self.assertTrue(arc.startswith("M16,10A2,2 90 1,0 16,14"), arc)

    def test_mirror_scale_flips_arc_sweep(self):
        self.assertIn("0 1,1", paths('<path transform="scale(-1 1)" d="M-14 12A2 2 0 1 0 -10 12"/>')[0])

    def test_skew_transform_is_refused(self):
        with self.assertRaises(tk.ConvertError) as e:
            tk.to_paths('<path transform="skewX(10)" d="M1 1L2 2"/>')
        self.assertIn("skewX", e.exception.problems[0])

    def test_arc_under_non_uniform_rotated_scale_is_refused(self):
        with self.assertRaises(tk.ConvertError):
            tk.to_paths('<g transform="rotate(30) scale(2 1)"><path d="M0 0A3 1 20 0 1 4 4"/></g>')

    def test_mask_is_refused_with_hint(self):
        svg = ('<mask id="m"><rect width="24" height="24" fill="#fff"/></mask>'
               '<circle cx="12" cy="12" r="8" mask="url(#m)"/>')
        with self.assertRaises(tk.ConvertError) as e:
            tk.to_paths(svg)
        self.assertTrue(any("перерисуй без маски" in p for p in e.exception.problems), e.exception.problems)

    def test_opacity_and_big_fill_are_refused(self):
        with self.assertRaises(tk.ConvertError) as e:
            tk.to_paths('<rect opacity=".3" x="2" y="2" width="20" height="20" fill="currentColor"/>')
        text = "\n".join(e.exception.problems)
        self.assertIn("opacity", text)
        self.assertIn("fill", text)

    def test_other_stroke_width_and_dasharray_are_refused(self):
        with self.assertRaises(tk.ConvertError) as e:
            tk.to_paths('<path stroke-width="2" stroke-dasharray="1 2" d="M1 1L5 5"/>')
        self.assertEqual(2, len(e.exception.problems))

    def test_small_filled_dot_becomes_stroked_circle(self):
        self.assertEqual(["M11.65,17A0.35,0.35 0 1,0 12.35,17A0.35,0.35 0 1,0 11.65,17Z"],
                         paths('<circle cx="12" cy="17" r="1.1" fill="currentColor" stroke="none"/>'))
        self.assertEqual(["M12,17H12.01"], paths('<circle cx="12" cy="17" r=".75" fill="currentColor" stroke="none"/>'))

    def test_thin_filled_bar_becomes_line(self):
        self.assertEqual(["M6.25,10.75H17.75"],
                         paths('<rect x="5.5" y="10" width="13" height="1.5" rx=".75" fill="currentColor" stroke="none"/>'))

    def test_geometry_notes_report_clipping(self):
        notes = tk.geometry_notes(tk.to_paths('<line x1="0" y1="12" x2="24" y2="12"/>')[0])
        self.assertIn("обрезается", notes[0])
        self.assertEqual([], tk.geometry_notes(tk.to_paths('<circle cx="12" cy="12" r="8"/>')[0]))


class CliTest(unittest.TestCase):

    def run_cli(self, icons, *args):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "icons.json"
            p.write_text(json.dumps(icons), encoding="utf-8")
            out, err = io.StringIO(), io.StringIO()
            with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
                code = tk.main(["--icons", str(p), *args])
            return code, out.getvalue(), err.getvalue()

    def test_snippet_matches_cmp_custom_icons_style(self):
        icons = [{"name": "PassportNew", "meaning": "m", "variants": [
            {"title": "a", "svg": '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 8h8"/>'}]}]
        code, out, _ = self.run_cli(icons, "--name", "PassportNew", "--variant", "1")
        self.assertEqual(0, code)
        self.assertIn("internal val PassportNewIcon: ImageVector by lazy {\n    outlineIcon(\n"
                      '        "PassportNew",\n', out)
        self.assertIn('        "M8,8H16",\n    )\n}', out)
        self.assertIn("CmpIcons.PassportNew -> PassportNewIcon", out)

    def test_long_path_is_split_into_concatenated_literals(self):
        d = "M2,2" + "".join(f"L{3 + k % 18},{4 + k % 15}" for k in range(40))
        code, out, _ = self.run_cli([{"name": "Long", "meaning": "m", "variants": [{"title": "a", "svg": f'<path d="{d}"/>'}]}],
                                    "--name", "Long", "--variant", "1")
        self.assertEqual(0, code)
        self.assertIn('" +\n            "', out)
        self.assertTrue(all(len(line) <= 120 for line in out.splitlines()))

    def test_mask_variant_exits_2_with_reason(self):
        icons = [{"name": "Off", "meaning": "m", "variants": [{"title": "a", "svg": '<path d="M1 1L5 5" mask="url(#x)"/>'}]}]
        code, out, err = self.run_cli(icons, "--name", "Off", "--variant", "1")
        self.assertEqual(2, code)
        self.assertEqual("", out)
        self.assertIn("перерисуй без маски", err)

    def test_unknown_variant_number(self):
        icons = [{"name": "A", "meaning": "m", "variants": [{"title": "a", "svg": '<path d="M1 1L5 5"/>'}]}]
        code, _, err = self.run_cli(icons, "--name", "A", "--variant", "3")
        self.assertEqual(2, code)
        self.assertIn("нумерация с 1", err)


class PreviewTest(unittest.TestCase):

    def test_validate_reports_missing_fields_and_wrapped_svg(self):
        errors = pv.validate([{"name": "bad name", "variants": [{"title": "t", "svg": "<svg><path/></svg>"}]}])
        text = "\n".join(errors)
        self.assertIn("PascalCase", text)
        self.assertIn("meaning", text)
        self.assertIn("без <svg>", text)

    def test_each_insertion_gets_unique_mask_ids(self):
        scope = pv.Scope()
        inner = '<mask id="m"><rect/></mask><circle mask="url(#m)"/>'
        a, b = scope(inner), scope(inner)
        self.assertNotEqual(a, b)
        self.assertIn('id="i1-m"', a)
        self.assertIn("url(#i2-m)", b)

    def test_html_has_every_variant_and_mockup(self):
        data = [{"name": "Lock", "meaning": "замок", "current": [{"d": "M1 1h2v2z"}],
                 "variants": [{"title": "A", "svg": '<path d="M5 5h14"/>'},
                              {"title": "B", "svg": '<mask id="k"/><path d="M5 5h14" mask="url(#k)"/>'}]}]
        page = pv.build_html(data, "t", "m", "icons.json", pv.FALLBACK_TOKENS)
        for marker in ("Сейчас", "1 · A", "2 · B", "Тулбар", "Строка списка", "Командная кнопка", "Чип",
                       "Плитка раздела", "Плашка / статус", "--variant 2", "не экспортируется"):
            self.assertIn(marker, page)
        self.assertNotIn('id="k"', page)

    def test_duotone_icon_is_filled_and_exported_to_drawable(self):
        data = [{"name": "mount_section_settings", "style": "duotone", "meaning": "плитка раздела",
                 "variants": [{"title": "A", "svg": '<path opacity=".3" d="M2 2h20v20H2z"/><path d="M6 6h4v4H6z"/>'}]}]
        self.assertEqual([], pv.validate(data))
        page = pv.build_html(data, "t", "m", "icons.json", pv.FALLBACK_TOKENS)
        self.assertIn(pv.WRAP_DUO, page)
        self.assertNotIn(pv.WRAP, page.split("Плитка раздела")[1].split("Плашка")[0])
        self.assertIn("экспорт в drawable ✓", page)
        self.assertIn("to_drawable.py", page)
        self.assertIn('fill="currentColor" stroke="none"', pv.sheet_svg(data))


if __name__ == "__main__":
    unittest.main()
