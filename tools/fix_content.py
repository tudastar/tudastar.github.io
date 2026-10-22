"""Tudástár tartalomjavító (egyszer lefuttatandó, de többször futtatva sem árt).

Futtatás a projekt gyökeréből:
    python tools/fix_content.py
    python tools/validate_content.py

Mit csinál:
  1. õ/û/Õ/Û -> ő/ű/Ő/Ű (a régi generátor Latin-2 helyett Latin-1 betűket írt)
  2. nyers LaTeX ($56 \\times 100$, $\\rightarrow$ ...) -> olvasható szöveg (56 · 100, →)
  3. a 4. osztályos tanmenetkártyák (`*_tm*`) kvízeinél kiegyensúlyozza a helyes válasz
     pozícióját (eddig ~74%-ban a B volt a jó válasz)
  4. megjelöli a tanmenetkártyákat: kártyán `"curriculum": true` (`*_tm*`),
     a content_2felev fájlokban a gyökérben `"curriculum": true`

A fájlok formázása (1 szóköz behúzás, nincs záró újsor) megmarad.
"""

import json
import random
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"

CHAR_FIX = str.maketrans({"õ": "ő", "û": "ű", "Õ": "Ő", "Û": "Ű"})
LATEX_BLOCK = re.compile(r"\$([^$\n]{1,80})\$")
LATEX_SYMBOLS = [
    (re.compile(r"\\rightarrow\b"), "→"),
    (re.compile(r"\\times\b"), "·"),
    (re.compile(r"\\cdot\b"), "·"),
    (re.compile(r"\\div\b"), ":"),
    (re.compile(r"\\square\b"), "□"),
    (re.compile(r"\\le\b"), "≤"),
    (re.compile(r"\\ge\b"), "≥"),
    (re.compile(r"\^\\circ"), "°"),
    (re.compile(r"\^2\b"), "²"),
]


def delatex_block(match: re.Match) -> str:
    text = match.group(1)
    text = re.sub(r"\\text\{([^}]*)\}", r"\1", text)
    for pattern, repl in LATEX_SYMBOLS:
        text = pattern.sub(repl, text)
    return re.sub(r" {2,}", " ", text).strip()


def fix_text(text: str) -> str:
    text = text.translate(CHAR_FIX)
    return LATEX_BLOCK.sub(delatex_block, text)


def fix_strings(obj):
    if isinstance(obj, str):
        return fix_text(obj)
    if isinstance(obj, list):
        return [fix_strings(v) for v in obj]
    if isinstance(obj, dict):
        return {k: fix_strings(v) for k, v in obj.items()}
    return obj


def with_key_after(d: dict, after: str, key: str, value) -> dict:
    """Beszúr egy kulcsot a megadott kulcs után (a JSON olvashatósága miatt)."""
    if d.get(key) == value:
        return d
    out = {}
    for k, v in d.items():
        if k == key:
            continue
        out[k] = v
        if k == after:
            out[key] = value
    if key not in out:
        out[key] = value
    return out


def rebalance_answers(cards: list, seed: str) -> int:
    """A tanmenetkártyák kérdéseinél egyenletesen szétteríti a helyes válasz pozícióját.

    Ha a pozíciók már kiegyensúlyozottak (egyik sem haladja meg a 35%-ot), nem nyúl hozzá,
    így a szkript ismételt futtatása nem keveri újra a válaszokat.
    """
    questions = [q for c in cards if "_tm" in c["id"] for q in c["quiz"]]
    if not questions:
        return 0
    counts = [0, 0, 0, 0]
    for q in questions:
        counts[q["answer"]] += 1
    if max(counts) / len(questions) <= 0.35:
        return 0

    rng = random.Random(seed)
    targets: list[int] = []
    while len(targets) < len(questions):
        block = [0, 1, 2, 3]
        rng.shuffle(block)
        targets.extend(block)

    moved = 0
    for q, target in zip(questions, targets):
        opts = q["options"]
        correct = opts.pop(q["answer"])
        opts.insert(target, correct)
        if target != q["answer"]:
            moved += 1
        q["answer"] = target
    return moved


def process(path: Path, is_second_semester: bool) -> list[str]:
    original = path.read_text(encoding="utf-8")
    root = fix_strings(json.loads(original))
    notes = []

    if is_second_semester:
        root = with_key_after(root, "availableFrom", "curriculum", True)

    cards = []
    for card in root.get("cards", []):
        if "_tm" in card["id"]:
            card = with_key_after(card, "pack", "curriculum", True)
        cards.append(card)
    root["cards"] = cards

    moved = rebalance_answers(cards, seed=path.name)
    if moved:
        notes.append(f"{moved} kérdés helyes válasza áthelyezve")

    updated = json.dumps(root, ensure_ascii=False, indent=1)
    if updated != original:
        path.write_text(updated, encoding="utf-8", newline="\n")
        notes.insert(0, "módosítva")
    return notes


def main() -> int:
    for dir_name in ("content", "content_2felev"):
        for path in sorted((ASSETS / dir_name).glob("*.json")):
            notes = process(path, is_second_semester=(dir_name == "content_2felev"))
            if notes:
                print(f"{dir_name}/{path.name}: {', '.join(notes)}")
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())
