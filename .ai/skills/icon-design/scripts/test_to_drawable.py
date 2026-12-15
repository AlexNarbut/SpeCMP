import contextlib
import importlib.util
import io
import json
import shutil
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True


def load(name):
    spec = importlib.util.spec_from_file_location(f"icon_design_{name}", HERE / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


td = load("to_drawable")
A = "{http://schemas.android.com/apk/res/android}"


def paths(svg):
    root = ET.fromstring(td.vector_xml(td.to_layers(svg)[0]))
    return [{k.replace(A, ""): v for k, v in p.attrib.items()} for p in root.iter("path")]


def problems(svg):
    with unittest.TestCase().assertRaises(td.ConvertError) as e:
        td.to_layers(svg)
    return "\n".join(e.exception.problems)


class ConvertTest(unittest.TestCase):

    def test_base_with_opacity_and_full_tone_detail(self):
        out = paths('<path opacity=".3" d="M2 2h20v20H2z"/><path d="M6 6h4v4H6z"/>')
        self.assertEqual([{"fillColor": "#FF000000", "fillAlpha": "0.3", "pathData": "M2,2H22V22H2Z"},
                          {"fillColor": "#FF000000", "pathData": "M6,6H10V10H6Z"}], out)

    def test_circle_and_rect_become_paths(self):
        out = paths('<circle cx="12" cy="12" r="2"/><rect x="4" y="4" width="16" height="16" rx="1"/>')
        self.assertEqual("M10,12A2,2 0 1,0 14,12A2,2 0 1,0 10,12Z", out[0]["pathData"])
        self.assertEqual("M5,4H19A1,1 0 0,1 20,5V19A1,1 0 0,1 19,20H5A1,1 0 0,1 4,19V5A1,1 0 0,1 5,4Z",
                         out[1]["pathData"])

    def test_ellipse_and_polygon_become_paths(self):
        out = paths('<ellipse cx="12" cy="12" rx="3" ry="1.5"/><polygon points="4 4 8 8 12 4"/>')
        self.assertEqual(["M9,12A3,1.5 0 1,0 15,12A3,1.5 0 1,0 9,12Z", "M4,4L8,8L12,4Z"],
                         [p["pathData"] for p in out])

    def test_evenodd_becomes_fill_type_and_is_inherited_from_group(self):
        out = paths('<path fill-rule="evenodd" d="M2 2h20v20H2zM6 6h4v4H6z"/>'
                    '<g fill-rule="evenodd" opacity=".3"><path d="M1 1h2v2H1z"/></g><path d="M3 3h1v1H3z"/>')
        self.assertEqual("evenOdd", out[0]["fillType"])
        self.assertEqual(("evenOdd", "0.3"), (out[1]["fillType"], out[1]["fillAlpha"]))
        self.assertNotIn("fillType", out[2])

    def test_relative_commands_are_absolutized(self):
        self.assertEqual("M3,3L5,5H8V10A2,2 0 0,1 10,12Z",
                         paths('<path d="M3 3l2 2h3v5a2 2 0 012 2z"/>')[0]["pathData"])

    def test_mask_is_refused_with_hint(self):
        text = problems('<mask id="m"><rect width="24" height="24" fill="#fff"/></mask>'
                        '<circle cx="12" cy="12" r="8" mask="url(#m)"/>')
        self.assertIn("evenodd", text)
        self.assertIn("mask/clip-path", text)

    def test_stroke_line_and_fill_none_are_refused(self):
        text = problems('<path stroke="currentColor" d="M1 1h4v4z"/><line x1="1" y1="1" x2="5" y2="5"/>'
                        '<rect fill="none" width="4" height="4"/>')
        self.assertEqual(3, text.count("обводку переведи в фигуру"))

    def test_transform_and_explicit_color_are_refused(self):
        text = problems('<g transform="translate(1 1)"><path d="M1 1h2v2z"/></g><path fill="#2F6BFF" d="M1 1h2v2z"/>')
        self.assertIn("transform", text)
        self.assertIn("цвет даёт tint", text)

    def test_odd_opacity_is_a_warning(self):
        _, warnings = td.to_layers('<path opacity=".5" d="M1 1h2v2z"/>')
        self.assertIn("подложка .3", warnings[0])

    def test_vector_round_trips_to_svg(self):
        xml = td.vector_xml(td.to_layers('<path opacity=".3" fill-rule="evenodd" d="M1 1h2v2H1z"/>')[0])
        self.assertIn('<path d="M1,1H3V3H1Z" opacity="0.3" fill-rule="evenodd"/>', td.vector_to_svg(xml))

    @unittest.skipUnless(any(shutil.which(t) or Path(t).exists() for t in td.RSVG), "нет rsvg-convert")
    def test_verify_catches_lost_geometry(self):
        svg = '<path opacity=".3" d="M2 2h20v20H2z"/><circle cx="12" cy="12" r="4"/>'
        self.assertLessEqual(td.verify(svg, td.vector_xml(td.to_layers(svg)[0])), 2)
        self.assertGreater(td.verify(svg, td.vector_xml(td.to_layers('<path d="M2 2h20v20H2z"/>')[0])), 2)


class CliTest(unittest.TestCase):

    def run_cli(self, icons, *args):
        with tempfile.TemporaryDirectory() as d:
            p = Path(d) / "icons.json"
            p.write_text(json.dumps(icons), encoding="utf-8")
            out, err = io.StringIO(), io.StringIO()
            with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
                code = td.main(["--icons", str(p), *args])
            return code, out.getvalue(), err.getvalue()

    def test_xml_matches_existing_drawables_and_finds_by_id(self):
        icons = [{"id": "mount.SETTINGS", "variants": [
            {"title": "a", "svg": '<path opacity=".3" d="M2 2h20v20H2z"/><path fill-rule="evenodd" d="M6 6h4v4H6z"/>'}]}]
        code, out, _ = self.run_cli(icons, "--name", "mount.SETTINGS", "--variant", "1")
        self.assertEqual(0, code)
        self.assertTrue(out.startswith('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                                       '    android:width="24dp"\n'), out)
        self.assertIn('        android:fillColor="#FF000000"\n        android:fillAlpha="0.3"\n'
                      '        android:pathData="M2,2H22V22H2Z" />', out)
        self.assertIn('        android:fillType="evenOdd"\n        android:pathData="M6,6H10V10H6Z" />\n</vector>\n', out)

    def test_mask_variant_exits_2_with_reason(self):
        icons = [{"name": "Off", "variants": [{"title": "a", "svg": '<path d="M1 1h4v4z" mask="url(#x)"/>'}]}]
        code, out, err = self.run_cli(icons, "--name", "Off", "--variant", "1")
        self.assertEqual(2, code)
        self.assertEqual("", out)
        self.assertIn("не переводится в vector drawable", err)


if __name__ == "__main__":
    unittest.main()
