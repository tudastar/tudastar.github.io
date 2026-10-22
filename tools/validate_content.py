"""Tudástár tartalomellenőrző.

Futtatás a projekt gyökeréből:
    python tools/validate_content.py

Hibát jelez (kilépési kód 1):
  - hibás JSON, hiányzó kötelező mező, ismeretlen kategória
  - duplikált kártya-azonosító (a 2. féléves kártyák `_2f` utótaggal számítanak)
  - érvénytelen válaszindex, nem 4 válaszlehetőség, ismétlődő válaszlehetőség
  - rossz kódolású magyar betű (õ, û, Õ, Û az ő, ű, Ő, Ű helyett)
  - nyers LaTeX-jelölés ($...$, \\times, \\text{...} stb.)
  - hibás availableFrom dátum

Figyelmeztet (kilépési kód 0):
  - ha egy fájlban bármelyik válaszpozíció aránya 40% fölött van
"""

import json
import re
import sys
from collections import Counter
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
CONTENT_DIRS = {"content": "", "content_2felev": "_2f"}

CATEGORIES = {
    "ANIMALS", "ENGLISH", "HUMAN_BODY", "EARTH", "NATURE_SCIENCE", "CULTURES",
    "HUNGARIAN", "MATH_LOGIC", "ARTS_EMOTIONS", "SPORT", "INVENTIONS", "HISTORY", "SPACE",
}
CARD_FIELDS = ["id", "title", "summary", "explanation", "quiz"]
BAD_CHARS = re.compile(r"[õûÕÛ]")
LATEX = re.compile(r"\$[^$\n]{1,80}\$|\\(times|text|rightarrow|square|circ|le|ge|cdot|div|frac)\b")
POSITION_WARN_RATIO = 0.40


def iter_strings(obj, path=""):
    if isinstance(obj, str):
        yield path, obj
    elif isinstance(obj, dict):
        for k, v in obj.items():
            yield from iter_strings(v, f"{path}.{k}" if path else k)
    elif isinstance(obj, list):
        for i, v in enumerate(obj):
            yield from iter_strings(v, f"{path}[{i}]")


def main() -> int:
    errors: list[str] = []
    warnings: list[str] = []
    seen_ids: dict[str, str] = {}
    total_cards = total_questions = 0

    for dir_name, suffix in CONTENT_DIRS.items():
        for path in sorted((ASSETS / dir_name).glob("*.json")):
            rel = f"{dir_name}/{path.name}"
            try:
                root = json.loads(path.read_text(encoding="utf-8"))
            except json.JSONDecodeError as e:
                errors.append(f"{rel}: hibás JSON ({e})")
                continue

            if root.get("category") not in CATEGORIES:
                errors.append(f"{rel}: ismeretlen kategória: {root.get('category')!r}")

            available_from = root.get("availableFrom")
            if available_from is not None:
                try:
                    date.fromisoformat(available_from)
                except ValueError:
                    errors.append(f"{rel}: hibás availableFrom dátum: {available_from!r}")

            for field_path, text in iter_strings(root):
                if BAD_CHARS.search(text):
                    errors.append(f"{rel}: rossz kódolású betű itt: {field_path}: {text[:70]!r}")
                if LATEX.search(text):
                    errors.append(f"{rel}: LaTeX-jelölés itt: {field_path}: {text[:70]!r}")

            positions: Counter = Counter()
            for card in root.get("cards", []):
                missing = [f for f in CARD_FIELDS if not card.get(f)]
                cid = card.get("id", "?")
                if missing:
                    errors.append(f"{rel}: {cid}: hiányzó mező(k): {', '.join(missing)}")
                full_id = cid + suffix
                if full_id in seen_ids:
                    errors.append(f"{rel}: duplikált azonosító {full_id} (először: {seen_ids[full_id]})")
                seen_ids[full_id] = rel
                total_cards += 1

                for q in card.get("quiz", []):
                    total_questions += 1
                    opts = q.get("options", [])
                    ans = q.get("answer")
                    qid = q.get("id", "?")
                    if len(opts) != 4:
                        errors.append(f"{rel}: {qid}: {len(opts)} válaszlehetőség (4 kell)")
                    if len(set(opts)) != len(opts):
                        errors.append(f"{rel}: {qid}: ismétlődő válaszlehetőség")
                    if not isinstance(ans, int) or not 0 <= ans < len(opts):
                        errors.append(f"{rel}: {qid}: érvénytelen válaszindex: {ans!r}")
                    else:
                        positions[ans] += 1

            n = sum(positions.values())
            if n:
                pos, cnt = positions.most_common(1)[0]
                if cnt / n > POSITION_WARN_RATIO:
                    warnings.append(
                        f"{rel}: a helyes válasz {cnt}/{n} esetben ({cnt * 100 // n}%) a(z) "
                        f"{'ABCD'[pos]} pozíción van"
                    )

    for w in warnings:
        print(f"FIGYELMEZTETÉS: {w}")
    for e in errors[:200]:
        print(f"HIBA: {e}")
    if len(errors) > 200:
        print(f"... és további {len(errors) - 200} hiba")
    print(f"\n{total_cards} kártya, {total_questions} kérdés, {len(errors)} hiba, {len(warnings)} figyelmeztetés")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())
