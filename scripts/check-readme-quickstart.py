#!/usr/bin/env python3
"""Checks that every README code block tagged with <!-- quickstart: PATH --> appears in PATH.

The quick start in README.md is copied from examples/quickstart, which CI builds against the
published artifacts. This keeps the two from drifting apart.
"""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parent.parent
readme = (root / "README.md").read_text(encoding="utf-8")
pattern = re.compile(r"<!-- quickstart: (\S+) -->\s*```[a-z]*\n(.*?)```", re.DOTALL)

blocks = pattern.findall(readme)
if not blocks:
    sys.exit("README.md has no quickstart blocks to check")

failures = []
for rel_path, block in blocks:
    target = root / rel_path
    if not target.is_file():
        failures.append(f"{rel_path}: file not found")
        continue
    if block.strip() not in target.read_text(encoding="utf-8"):
        failures.append(f"{rel_path}: README block is not in the file:\n{block}")

if failures:
    print("README quick start is out of date with examples/quickstart:", file=sys.stderr)
    for failure in failures:
        print(f"- {failure}", file=sys.stderr)
    sys.exit(1)

print(f"README quick start matches examples/quickstart ({len(blocks)} blocks).")
