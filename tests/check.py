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
        cls.project = Path(temp.name).resolve() / "Café project"
        cls.skill = shutil.copytree(SKILL, cls.project / ".agents/skills/miuix")

    def document_pairs(self):
        zh = ROOT / "docs/zh-CN"
        pairs = {ROOT / f"{name}.md": ROOT / f"{name}.zh-CN.md" for name in ("README", "CAPABILITIES")}
        pairs[self.skill / "SKILL.md"] = zh / "SKILL.zh-CN.md"
        for doc in (self.skill / "references").glob("*.md"):
            pairs[doc] = zh / "references" / doc.name
        self.assertEqual(set(zh.rglob("*.md")), {p for p in pairs.values() if p.is_relative_to(zh)})
        self.assertEqual(set(self.skill.rglob("*.md")), {p for p in pairs if p.is_relative_to(self.skill)})
        return pairs

    def test_bilingual_guides(self):
        # Compare technical examples and identifiers, not translated prose or text diagrams.
        versions = re.compile(r"\bv?\d+(?:\.\d+)+(?:-[a-z]+\d+)?\b", re.ASCII)
        samples = re.compile(r"^```(?!text$)(\w+)\n(.*?)^```$", re.MULTILINE | re.DOTALL)
        inline = re.compile(r"(?<!`)`([^`\n]+)`(?!`)")
        for en, zh in self.document_pairs().items():
            with self.subTest(guide=en.name):
                source = en.read_text(encoding="utf-8")
                translation = zh.read_text(encoding="utf-8")
                if en.name == "SKILL.md":
                    # The bilingual trigger metadata belongs only to the installable entry.
                    header, separator, source = source.partition("\n---\n")
                    self.assertTrue(separator and header.startswith("---\nname: miuix\n"))
                    self.assertRegex(header, r"[\u4e00-\u9fff]")
                # Repository pages also include language switchers. The installed guides do not.
                if en.is_relative_to(self.skill):
                    self.assertNotRegex(source, r"[\u4e00-\u9fff]")
                self.assertRegex(translation, r"[\u4e00-\u9fff]")
                self.assertEqual(set(versions.findall(source)), set(versions.findall(translation)))
                self.assertEqual(samples.findall(source), samples.findall(translation))
                if en.name != "SKILL.md":
                    self.assertEqual(set(inline.findall(source)), set(inline.findall(translation)))

    def test_markdown(self):
        pairs = self.document_pairs()
        english = {zh: en for en, zh in pairs.items()}
        anchors, links = {}, []
        guide = self.skill / "references/verify.md"
        sources = {guide: set(), pairs[guide]: set()}
        for doc in [*pairs, *english]:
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
                    elif english.get(doc, doc).is_relative_to(self.skill):
                        self.assertTrue(doc in sources and "sources" in anchors[doc],
                                        f"{where}: keep optional source links in verify.md#sources")
                        sources[doc].add(link.replace("/docs/zh_CN/", "/docs/") if doc in english else link)
            self.assertIsNone(fence, doc)
            self.assertNotEqual(row, 1, doc)
        destinations = {doc: set() for doc in anchors}
        for doc, link, where in links:
            path, _, anchor = link.partition("#")
            path = unquote(path)
            self.assertFalse(Path(path).is_absolute(), where)
            target = (doc.parent / path).resolve() if path else doc
            if doc.is_relative_to(self.skill):
                self.assertTrue(target.is_relative_to(self.skill), f"{where}: link leaves the installed skill")
            elif target.is_relative_to(SKILL):
                target = self.skill / target.relative_to(SKILL)
            self.assertTrue(target in anchors or target.is_relative_to(self.skill), where)
            self.assertTrue(target.is_file(), f"{where}: {link}")
            if anchor:
                self.assertIn(unquote(anchor), anchors.get(target, ()), where)
            destinations[doc].add((target, unquote(anchor)))

        # Offline: check the release pin and bilingual targets, not network availability.
        self.assertTrue(sources[guide], "Missing versioned source links")
        self.assertEqual(sources[guide], sources[pairs[guide]])
        entry = (self.skill / "SKILL.md").read_text(encoding="utf-8")
        for url in sources[guide]:
            if re.search(r"/commit/[0-9a-f]{40}$", url):
                continue
            tag = re.search(r"/(?:blob|tree)/v(\d+\.\d+\.\d+[^/]*)", url)
            self.assertIsNotNone(tag, f"Pin the source link to a release: {url}")
            self.assertIn(f"`{tag[1]}`", entry, url)

        for en, zh in pairs.items():
            with self.subTest(guide=en.name):
                self.assertEqual(anchors[en], anchors[zh])
                # Only the repository landing pages link out to their translations.
                if not en.is_relative_to(self.skill):
                    self.assertIn((zh, ""), destinations[en])
                    destinations[en].remove((zh, ""))
                expected = {(pairs.get(path, path), anchor) for path, anchor in destinations[en]}
                expected.add((en, ""))
                if en.parent == self.skill / "references":
                    expected.add((pairs[self.skill / "SKILL.md"], ""))
                self.assertEqual(expected, destinations[zh])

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
