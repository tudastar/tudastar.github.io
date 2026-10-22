"""Előre legyártott tartalomadatbázis készítése a JSON tananyagból.

Futtatás a projekt gyökeréből (minden JSON-módosítás után):
    python tools/build_content_db.py

Kimenet:
  app/src/main/assets/db/content.db            – a kártyák, memóriapárok, szókirakó szavak SQLite-ban
  app/src/main/assets/db/content_manifest.json – a JSON-források hash-e (az app ebből látja, ha újra kell tölteni)
  app/src/test/resources/normalization_samples.json – keresőnormalizálási minták a Kotlin unit teszthez

Az app első indításkor (és minden tartalomváltozás után) ezt a fájlt csatolja és egy lépésben
átmásolja, így nem kell ~1000 kártyát JSON-ból feldolgoznia és indexelnie.
A ContentDbUpToDateTest unit teszt elbukik, ha a JSON változott, de ez a szkript nem futott le.
"""

import hashlib
import json
import sqlite3
import sys
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
DB_DIR = ASSETS / "db"
TEST_RESOURCES = ROOT / "app" / "src" / "test" / "resources"
CONTENT_DIRS = [("content", False), ("content_2felev", True)]

# Ugyanaz az algoritmus, mint a Kotlin SearchText.normalize – a két oldal egyezését
# a normalization_samples.json alapján a SearchTextSamplesTest ellenőrzi.
ACCENTED = "áàâäãåéèêëíìîïóòôöõőúùûüűýÿçñ"
PLAIN = "aaaaaaeeeeiiiioooooouuuuuyycn"
assert len(ACCENTED) == len(PLAIN)


def normalize(text: str) -> str:
    out = []
    pending_space = False
    for raw in text:
        ch = raw.lower() if len(raw.lower()) == 1 else raw
        if "a" <= ch <= "z" or "0" <= ch <= "9":
            mapped = ch
        elif ord(ch) < 128:
            mapped = None
        else:
            i = ACCENTED.find(ch)
            if i >= 0:
                mapped = PLAIN[i]
            elif ch.isalnum():
                mapped = unicodedata.normalize("NFD", ch)[0]
            else:
                mapped = None
        if mapped is None:
            pending_space = True
        else:
            if pending_space and out:
                out.append(" ")
            pending_space = False
            out.append(mapped)
    return "".join(out)


def content_files() -> list[Path]:
    files = []
    for dir_name, _ in CONTENT_DIRS:
        files.extend(sorted((ASSETS / dir_name).glob("*.json")))
    return files


def content_hash() -> str:
    """A JSON-források hash-e. A Kotlin oldal (ContentDbUpToDateTest) ugyanígy számolja."""
    digest = hashlib.sha256()
    for path in content_files():
        rel = path.relative_to(ASSETS).as_posix()
        digest.update(rel.encode("utf-8"))
        digest.update(b"\n")
        # sorvég-független: a git Windows-on CRLF-re is alakíthatná
        digest.update(path.read_bytes().replace(b"\r\n", b"\n"))
        digest.update(b"\n")
    return digest.hexdigest()


SCHEMA = """
CREATE TABLE cards (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,
    pack INTEGER NOT NULL,
    title TEXT NOT NULL,
    summary TEXT NOT NULL,
    everyday TEXT NOT NULL,
    explanation TEXT NOT NULL,
    example TEXT NOT NULL,
    did_you_know TEXT NOT NULL,
    takeaways_json TEXT NOT NULL,
    read_time INTEGER NOT NULL,
    quiz_json TEXT NOT NULL,
    is_curriculum INTEGER NOT NULL DEFAULT 0,
    available_from TEXT,
    search_title TEXT NOT NULL,
    search_text TEXT NOT NULL
);
CREATE TABLE memory_pairs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    category TEXT NOT NULL,
    pair_a TEXT NOT NULL,
    pair_b TEXT NOT NULL
);
CREATE TABLE scramble_words (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    category TEXT NOT NULL,
    word TEXT NOT NULL,
    hint TEXT NOT NULL,
    lang TEXT NOT NULL
);
"""

HU_NAMES = {
    "ANIMALS": "Állatok", "ENGLISH": "Angol nyelv", "HUMAN_BODY": "Emberi test", "EARTH": "Föld és földrajz",
    "NATURE_SCIENCE": "Környezet és természet", "CULTURES": "Kultúrák és népek", "HUNGARIAN": "Magyar nyelv",
    "MATH_LOGIC": "Matematika és logika", "ARTS_EMOTIONS": "Művészet és érzelmek", "SPORT": "Sport és mozgás",
    "INVENTIONS": "Találmányok és technika", "HISTORY": "Történelem", "SPACE": "Világűr",
}


def build() -> int:
    sys.path.insert(0, str(ROOT / "tools"))
    import validate_content  # noqa: E402  (a validátor ugyanebben a mappában van)

    if validate_content.main() != 0:
        print("\nA tartalom hibás, az adatbázis nem készült el. Javítsd a hibákat (tools/fix_content.py).")
        return 1

    DB_DIR.mkdir(parents=True, exist_ok=True)
    db_path = DB_DIR / "content.db"
    tmp_path = DB_DIR / "content.db.tmp"
    if tmp_path.exists():
        tmp_path.unlink()

    db = sqlite3.connect(tmp_path)
    db.executescript(SCHEMA)
    samples = {}
    n_cards = 0

    for dir_name, is_expansion in CONTENT_DIRS:
        for path in sorted((ASSETS / dir_name).glob("*.json")):
            root = json.loads(path.read_text(encoding="utf-8"))
            category = root["category"]
            file_curriculum = bool(root.get("curriculum", False))
            available_from = root.get("availableFrom") or None

            for card in root.get("cards", []):
                cid = card["id"] + ("_2f" if is_expansion else "")
                quiz = [
                    {
                        "id": q.get("id") or f"{cid}_q{i}",
                        "question": q.get("question", ""),
                        "options": q.get("options", []),
                        "answer": q.get("answer", 0),
                        "explanation": q.get("explanation", ""),
                    }
                    for i, q in enumerate(card.get("quiz", []))
                ]
                takeaways = card.get("takeaways", [])
                search_source = " ".join([
                    card.get("title", ""), card.get("summary", ""), card.get("explanation", ""),
                    card.get("didYouKnow", ""), card.get("example", ""), " ".join(takeaways), HU_NAMES[category],
                ])
                search_title = normalize(card.get("title", ""))
                samples[card.get("title", "")] = search_title
                db.execute(
                    "INSERT OR REPLACE INTO cards VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    (
                        cid, category, card.get("pack", 0), card.get("title", ""), card.get("summary", ""),
                        card.get("everyday", ""), card.get("explanation", ""), card.get("example", ""),
                        card.get("didYouKnow", ""), json.dumps(takeaways, ensure_ascii=False), card.get("readTime", 3),
                        json.dumps(quiz, ensure_ascii=False), 1 if card.get("curriculum", file_curriculum) else 0,
                        available_from, search_title, normalize(search_source),
                    ),
                )
                n_cards += 1

            for pair in root.get("pairs", []):
                db.execute("INSERT INTO memory_pairs (category, pair_a, pair_b) VALUES (?,?,?)",
                           (category, pair.get("a", ""), pair.get("b", "")))
            for word in root.get("words", []):
                db.execute("INSERT INTO scramble_words (category, word, hint, lang) VALUES (?,?,?,?)",
                           (category, word.get("word", ""), word.get("hint", ""), word.get("lang", "hu")))

    db.commit()
    db.execute("VACUUM")
    db.close()
    tmp_path.replace(db_path)

    manifest = {
        "contentHash": content_hash(),
        "cards": n_cards,
        "generator": "tools/build_content_db.py",
    }
    (DB_DIR / "content_manifest.json").write_text(json.dumps(manifest, indent=1), encoding="utf-8", newline="\n")

    # Extra minták az ékezetkezelés teljes lefedéséhez
    for extra in ["Mátyás KIRÁLY, Ősi", "Tündérrózsa  gyümölcs!", "őóűú", "Ça va? Ñandú, 4. osztály"]:
        samples[extra] = normalize(extra)
    TEST_RESOURCES.mkdir(parents=True, exist_ok=True)
    (TEST_RESOURCES / "normalization_samples.json").write_text(
        json.dumps(samples, ensure_ascii=False, indent=1), encoding="utf-8", newline="\n"
    )

    print(f"\nKész: {db_path.relative_to(ROOT)} ({n_cards} kártya, {db_path.stat().st_size // 1024} KB)")
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(build())
