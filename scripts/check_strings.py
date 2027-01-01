#!/usr/bin/env python3
"""Static localization, AAPT2 escaping, and pure-black theme guardrail checker for Wateera."""
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
EN_PATH = ROOT / "app/src/main/res/values/strings.xml"
AR_PATH = ROOT / "app/src/main/res/values-ar/strings.xml"
SRC_MAIN = ROOT / "app/src/main"

PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[sdif]")


def load_strings(path: Path) -> dict[str, str]:
    tree = ET.parse(path)
    out = {}
    for el in tree.getroot().findall("string"):
        name = el.attrib["name"]
        if name in out:
            print(f"ERROR: Duplicate string key '{name}' in {path}")
            sys.exit(1)
        out[name] = el.text or ""
    return out


def check_unescaped_apostrophes(path: Path, strings: dict[str, str]) -> list[str]:
    bad = []
    for k, v in strings.items():
        if re.search(r"(?<!\\)'", v):
            bad.append(f"{path.name}: {k} -> {v!r}")
    return bad


def check_pure_black() -> list[str]:
    hits = []
    black_re = re.compile(r"(#000000(?![0-9a-fA-F])|Color\.Black\b|0xFF000000\b)", re.IGNORECASE)
    for f in SRC_MAIN.rglob("*"):
        if f.suffix not in {".kt", ".xml"}:
            continue
        text = f.read_text(encoding="utf-8", errors="ignore")
        for idx, line in enumerate(text.splitlines(), 1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("/*") or stripped.startswith("*"):
                continue
            if black_re.search(line):
                hits.append(f"{f.relative_to(ROOT)}:{idx}: {stripped}")
    return hits


def main() -> None:
    en = load_strings(EN_PATH)
    ar = load_strings(AR_PATH)

    only_en = sorted(set(en) - set(ar))
    only_ar = sorted(set(ar) - set(en))
    errors = []
    if only_en:
        errors.append(f"Keys missing in values-ar/strings.xml: {only_en}")
    if only_ar:
        errors.append(f"Keys missing in values/strings.xml: {only_ar}")

    for k in sorted(set(en) & set(ar)):
        p_en = sorted(PLACEHOLDER_RE.findall(en[k]))
        p_ar = sorted(PLACEHOLDER_RE.findall(ar[k]))
        if p_en != p_ar:
            errors.append(f"Placeholder mismatch for '{k}': EN={p_en} AR={p_ar}")

    apos_en = check_unescaped_apostrophes(EN_PATH, en)
    apos_ar = check_unescaped_apostrophes(AR_PATH, ar)
    if apos_en or apos_ar:
        errors.append(f"Unescaped apostrophes (must use \\'): {apos_en + apos_ar}")

    black_hits = check_pure_black()
    if black_hits:
        errors.append("Pure black forbidden violation(s):\n  " + "\n  ".join(black_hits))

    if errors:
        print("GUARDRAIL CHECK FAILED:")
        for e in errors:
            print(" -", e)
        sys.exit(1)

    print(f"OK: {len(en)} EN strings == {len(ar)} AR strings, placeholders match, XML escaping clean, 0 pure-black violations.")


if __name__ == "__main__":
    main()
