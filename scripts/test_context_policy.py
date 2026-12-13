import os
import re
import subprocess
import unittest
from pathlib import Path, PurePosixPath

ARCHIVE = re.compile(
    r"(?:^|[._ -])(?:plans?|planning|archives?|archived)(?=$|[._ -])|计划|归档",
    re.IGNORECASE,
)
ROUTER = {"agents.md", "claude.md", "gemini.md", "copilot-instructions.md",
          ".cursorrules", ".windsurfrules"}
INSTRUCTION = re.compile(
    r"(?i)(?:^|/)(?:skills?|rules|\.cursor|\.claude|\.agents?|\.codex)/"
    r"|\.(?:mdc|rules|instructions\.md)$|(?:^|/)(?:skill|glossary|(?:[\w-]+[-_])?rules)\.md$"
)
LINK = re.compile(r"\[[^]]*]\(([^)#? ]+)(?:[#?][^)]*)?\)")


def archived(path):
    p = PurePosixPath(path)
    return any(ARCHIVE.search(part) for part in p.parts[:-1]) or (
        p.suffix.lower() in {".md", ".mdx", ".mdc", ".markdown", ".adoc", ".rst"}
        and ARCHIVE.search(p.stem) is not None
    )


def unreachable(files, tracked=()):
    pending = [p for p in files if p.name.lower() in ROUTER or p == Path("README.md")]
    visited = set()
    while pending:
        p = pending.pop()
        if p in visited:
            continue
        visited.add(p)
        for link in LINK.findall(files[p]):
            if ":" in link:
                continue
            target = Path(os.path.normpath(p.parent / link))
            if target in files:
                pending.append(target)
            elif p.name.lower() in ROUTER and not link.startswith("/") and target.as_posix() not in tracked:
                raise ValueError(f"{p}: missing route {link}")
    return {p for p in files if INSTRUCTION.search(p.as_posix())} - visited


class ContextPolicy(unittest.TestCase):
    def test_reserved_paths(self):
        for path in ("plans/x.png", "src/Archive/data", ".plans/x", "docs/old-plans/x",
                     "docs/ARCHIVED/x", "docs/归档/a", "docs/UI_REFACTOR_PLAN.md"):
            self.assertTrue(archived(path), path)
        for path in ("src/Planner.kt", "src/Archive.kt", "docs/planet.md", "x/ph_archive.xml"):
            self.assertFalse(archived(path), path)

    def test_real_links(self):
        root, rule = Path("README.md"), Path(".cursor/rules/ui.mdc")
        files = {root: str(rule), rule: "[self](ui.mdc)"}
        self.assertEqual(unreachable(files), {rule})
        files[root] = "[UI](.cursor/rules/ui.mdc#menus)"
        self.assertFalse(unreachable(files))
        for name in ("rules.md", "UI-RULES.md", "glossary.md", "SKILL.md"):
            orphan = Path("docs") / name
            self.assertEqual(unreachable({orphan: ""}), {orphan})
        with self.assertRaises(ValueError):
            unreachable({Path("AGENTS.md"): "[rules](missing.md)"})

    def test_tracked_context(self):
        paths = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")[:-1]
        self.assertEqual([p for p in paths if archived(p)], [], "Use issues or Git history")
        docs = {}
        for name in paths:
            p = Path(name)
            router = p.name.lower() in ROUTER
            if not router and p.suffix.lower() not in {".md", ".mdx", ".mdc", ".markdown", ".rules"}:
                continue
            if router:
                self.assertLessEqual(p.stat().st_size, 2048, name)
            docs[p] = p.read_text(encoding="utf-8")
        self.assertEqual(unreachable(docs, set(paths)), set(), "Link instructions from README or the router")


if __name__ == "__main__":
    unittest.main()
