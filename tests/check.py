"""Offline regression checks for the packaged Miuix skill (Python 3.9+)."""

import re
import shutil
import subprocess
import sys
import unittest
from itertools import product
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import unquote

ROOT = Path(__file__).resolve().parents[1]
SKILL = ROOT / "skills/miuix"
PACKAGE = "com.java.demo"


class PackageChecks(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        temp = TemporaryDirectory()
        cls.addClassCleanup(temp.cleanup)
        cls.project = Path(temp.name).resolve() / "示例 project"
        cls.skill = shutil.copytree(SKILL, cls.project / ".agents/skills/miuix")

    def test_markdown(self):
        anchors, links = {}, []
        self.assertTrue((self.skill / "SKILL.md").is_file())
        root_docs = {ROOT / "README.md", ROOT / "CAPABILITIES.md"}
        for doc in [*root_docs, *self.skill.rglob("*.md")]:
            anchors[doc] = set()
            fence, columns, row = None, 0, 0
            for number, line in enumerate(doc.read_text(encoding="utf-8").splitlines(), 1):
                where = f"{doc}:{number}"
                line = line.strip()
                if fence:
                    if line == fence:
                        fence = None
                    continue
                if line.startswith("|"):
                    self.assertTrue(line.endswith("|"), where)
                    cells = re.split(r"(?<!\\)\|", line[1:-1])
                    columns = columns or len(cells)
                    self.assertEqual(len(cells), columns, where)
                    row += 1
                    if row == 2:
                        for cell in cells:
                            self.assertRegex(cell.strip(), r"^:?-+:?$", where)
                else:
                    self.assertNotEqual(row, 1, where)
                    columns = row = 0
                marker = re.match(r"(`{3,}|~{3,})", line)
                if marker:
                    fence = marker[1]
                    continue
                for anchor in re.findall(r'<a id="([^"]+)"', line):
                    self.assertNotIn(anchor, anchors[doc], where)
                    anchors[doc].add(anchor)
                for link in re.findall(r"\]\(([^)]*)\)", line):
                    if not link.startswith(("https://", "http://")):
                        links.append((doc, link, where))
            self.assertIsNone(fence, doc)
            self.assertNotEqual(row, 1, doc)
        for doc, link, where in links:
            path, _, anchor = link.partition("#")
            target = doc.parent / unquote(path) if path else doc
            self.assertFalse(Path(unquote(path)).is_absolute(), where)
            target = target.resolve()
            if doc in root_docs and target.is_relative_to(SKILL):
                target = self.skill / target.relative_to(SKILL)
            self.assertTrue(target.is_relative_to(self.skill) or (doc in root_docs and target in root_docs), where)
            self.assertTrue(target.is_file(), f"{where}: {link}")
            if anchor:
                self.assertIn(unquote(anchor), anchors.get(target, ()), where)

    def generate(self, platform, *flags, theme="os3", layout="compact", package=PACKAGE,
                 out="generated", skill=None, error=False):
        cmd = [sys.executable, "-I", (skill or self.skill) / "scripts/starter.py",
               "--platform", platform, "--theme", theme, "--layout", layout,
               "--package", package, "--out", out, *flags]
        result = subprocess.run(cmd, cwd=self.project, capture_output=True, encoding="utf-8")
        self.assertEqual(result.returncode, 2 if error else 0, result.stderr)
        return result.stdout

    def test_generation(self):
        guide = (self.skill / "SKILL.md").read_text(encoding="utf-8")
        for platform, theme, layout in product(("android", "jvm", "kmp"), ("os3", "os4"), ("compact", "adaptive")):
            targets = {"android": [None], "jvm": [None, ""], "kmp": [None, "", "jvm", "work_pc2"]}
            for target in targets[platform]:
                with self.subTest(platform=platform, theme=theme, layout=layout, target=target):
                    flags = [] if target is None else ["--window"]
                    if target:
                        flags += ["--jvm-target", target]
                    out = self.project / "generated"
                    stdout = self.generate(platform, *flags, theme=theme, layout=layout)
                    files = {p.relative_to(out): p.read_text(encoding="utf-8") for p in out.rglob("*.kt")}
                    shutil.rmtree(out)
                    kmp = platform == "kmp"
                    shared = "commonMain" if kmp else "main"
                    desktop = (target or "desktop") + "Main" if kmp else "main"
                    folder = Path("kotlin/com/java/demo")
                    base = Path("src") / shared / folder
                    expected = {base / name for name in ("Settings.kt", "SettingsShell.kt", "DialogFocus.kt")}
                    version = re.search(r'val miuixVersion = "([^"]+)"', stdout)
                    self.assertIsNotNone(version)
                    self.assertIn(f"`{version[1]}`", guide)
                    self.assertIn('implementation("androidx.navigationevent:navigationevent-compose:1.2.0")', stdout)
                    effect = "glass" if theme == "os4" else "blur"
                    modules = ["ui", "icons-symbol", "preference", effect]
                    if target is not None:
                        expected.add(Path("src") / desktop / folder / "SettingsWindow.kt")
                        modules.append("window")
                        if kmp:
                            self.assertRegex(stdout, rf'named\("{desktop}"\)\s*\{{[^}}]*:miuix-window:')
                    self.assertEqual(files.keys(), expected)
                    for text in files.values():
                        self.assertIn(f"package {PACKAGE}", text.splitlines())
                    suffix = {"kmp": "", "android": "-android", "jvm": "-desktop"}[platform]
                    deps = re.findall(r'(\w+)\("top\.yukonga\.miuix\.kmp:miuix-([\w-]+):\$miuixVersion"\)', stdout)
                    self.assertCountEqual(deps, [("api" if kmp and m == "ui" else "implementation", m + suffix) for m in modules])
                    if kmp:
                        self.assertIn("commonMain.dependencies", stdout)

    def test_invalid(self):
        for platform, package, flags in [
            ("kmp", "java.demo", []), ("jvm", "java.demo", []), ("kmp", "java", ["--window"]),
            ("android", PACKAGE, ["--window"]), ("kmp", PACKAGE, ["--jvm-target", "jvm"]),
            ("jvm", PACKAGE, ["--window", "--jvm-target", "custom"]),
            *(("kmp", PACKAGE, ["--window", "--jvm-target", t]) for t in ("common", "../bad", "2pc")),
            *(("android", p, []) for p in ("kotlin.demo", "a.when", "a..b", "a.b-c", "a.1b", "a/b")),
        ]:
            with self.subTest(platform=platform, package=package, flags=flags):
                self.generate(platform, *flags, package=package, out="invalid", error=True)
                self.assertFalse((self.project / "invalid").exists())

    def test_offline_copy_and_overwrite(self):
        out = self.project / "existing"
        original = self.generate("kmp", "--window", skill=SKILL, out=out.name)
        baseline = out.rename(self.project / "original")
        self.assertEqual(self.generate("kmp", "--window", out=out.name), original)
        for file in baseline.rglob("*.kt"):
            self.assertEqual((out / file.relative_to(baseline)).read_bytes(), file.read_bytes())
        shared = next(out.rglob("Settings.kt"))
        shared.write_bytes(b"user changes")
        self.generate("kmp", "--window", out=out.name, error=True)
        self.assertEqual(shared.read_bytes(), b"user changes")


if __name__ == "__main__":
    unittest.main()
