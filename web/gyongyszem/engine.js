/*
 * Gyöngyszem – a módszer „motorja”: szoroban-szimuláció, szabályosztályozás, feladatgenerátor és a 36 hetes tanmenet.
 * Nincs benne felület, így a böngésző és a Node-os teszt (tools/test_gyongyszem.mjs) is ugyanezt használja.
 *
 * Szabálytípusok (rudanként):
 *   direct – közvetlen lépés, nem kell váltani
 *   small  – kis barát: az Ötös segít (párok összege 5)
 *   big    – nagy barát: a tizes rúd segít (párok összege 10)
 *   mixed  – vegyes: kis és nagy barát együtt
 */
(function (root, factory) {
  const api = factory();
  if (typeof module === 'object' && module.exports) module.exports = api;
  else root.GY = api;
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  const MINUS = '−';
  const WORD = ['nulla', 'egy', 'kettő', 'három', 'négy', 'öt', 'hat', 'hét', 'nyolc', 'kilenc', 'tíz'];
  const RANK = { direct: 0, small: 1, big: 2, mixed: 3 };
  const TYPE_NAME = { direct: 'Közvetlen', small: 'Kis barát', big: 'Nagy barát', mixed: 'Vegyes' };

  /* ---------- szoroban-logika ---------- */

  /** Egy rúd egy lépése: v a rúd jegye, n a hozzáadott/elvett jegy. Visszaad: [típus, átvitel a következő rúdra]. */
  function digitStep(v, n, add) {
    const u = Math.floor(v / 5), l = v % 5, nu = Math.floor(n / 5), nl = n % 5;
    if (add) {
      if (v + n <= 9) return (u + nu <= 1 && l + nl <= 4) ? ['direct', 0] : ['small', 0];
      return [digitStep(v, 10 - n, false)[0] === 'direct' ? 'big' : 'mixed', 1];
    }
    if (v - n >= 0) return (u - nu >= 0 && l - nl >= 0) ? ['direct', 0] : ['small', 0];
    return [digitStep(v, 10 - n, true)[0] === 'direct' ? 'big' : 'mixed', -1];
  }

  const digitsOf = (x) => String(x).padStart(7, '0').split('').reverse().map(Number);

  /** A total-ra alkalmazott tag minden rúdlépésének típusa (az átvitelekkel együtt). */
  function applyTerm(total, term) {
    const add = term > 0, d = digitsOf(total), nd = digitsOf(Math.abs(term));
    const types = [];
    for (let i = 0; i < 7; i++) {
      if (!nd[i]) continue;
      let [t, c] = digitStep(d[i], nd[i], add);
      types.push(t);
      d[i] = (d[i] + (add ? nd[i] : -nd[i]) + 10) % 10;
      let j = i + 1;
      while (c) { const [t2, c2] = digitStep(d[j], 1, c > 0); types.push(t2); d[j] = (d[j] + c + 10) % 10; c = c2; j++; }
    }
    return types;
  }
  const termRank = (total, term) => Math.max(0, ...applyTerm(total, term).map(t => RANK[t]));

  /** A gyerek nyelvén: mit mondunk és milyen részmozdulatok (egységnyi helyi értékben) kellenek. */
  function ruleFor(v, n, add) {
    const [type] = digitStep(v, n, add);
    const m = 10 - n;
    let say, parts;
    if (type === 'direct') { say = add ? `${WORD[n]} hozzá` : `${WORD[n]} el`; parts = [add ? n : -n]; }
    else if (type === 'small') { say = add ? `öt hozzá, ${WORD[5 - n]} el` : `öt el, ${WORD[5 - n]} hozzá`; parts = add ? [5, -(5 - n)] : [-5, 5 - n]; }
    else if (type === 'big') { say = add ? `tíz fel, ${WORD[m]} el` : `tíz el, ${WORD[m]} hozzá`; parts = add ? [10, -m] : [-10, m]; }
    else { say = add ? `tíz fel, öt el, ${WORD[5 - m]} hozzá` : `tíz el, öt hozzá, ${WORD[5 - m]} el`; parts = add ? [10, -5, 5 - m] : [-10, 5, -(5 - m)]; }
    return { type, say, parts };
  }

  const ROD_NAME = ['az egyes rúdon', 'a tizes rúdon', 'a százas rúdon'];
  const PART_SAY = (p) => {
    const a = Math.abs(p);
    if (a === 10) return p > 0 ? 'tíz fel' : 'tíz el';
    return p > 0 ? `${WORD[a]} hozzá` : `${WORD[a]} el`;
  };

  /**
   * Egy tag levezetése lépésenként, a bemutatóhoz és a súgóhoz.
   * Visszaad: { total, end, rods: [{ rod, digit, type, say, moves: [{ value, say }] }] }
   * A rudakat balról jobbra (nagyobb helyi értéktől) dolgozzuk fel, ahogy a módszer tanítja.
   */
  function explainTerm(total, term) {
    const add = term > 0, nd = digitsOf(Math.abs(term));
    const rods = [];
    let cur = total;
    for (let i = 6; i >= 0; i--) {
      if (!nd[i]) continue;
      const place = 10 ** i, v = digitsOf(cur)[i];
      const r = ruleFor(v, nd[i], add);
      const moves = r.parts.map(p => { cur += p * place; return { value: cur, say: PART_SAY(p), rod: Math.abs(p) === 10 ? i + 1 : i }; });
      rods.push({ rod: i, digit: nd[i], type: r.type, say: r.say, moves });
    }
    return { total, end: cur, rods };
  }

  /** Egy szám kirakásának leírása egy rúdra (0–9). */
  function describeDigit(v) {
    const five = v >= 5, k = v % 5;
    if (v === 0) return 'minden gyöngy távol a léctől';
    const a = [];
    if (five) a.push('az Ötös lent a lécnél');
    if (k) a.push(`${WORD[k]} Egyes fent a lécnél`);
    return a.join(', és ');
  }

  /* ---------- feladatgenerátor ---------- */

  function mulberry32(a) {
    return () => { a |= 0; a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
  }
  const ri = (rnd, a, b) => a + Math.floor(rnd() * (b - a + 1));

  /**
   * Feladatsor: rank = a legnehezebb megengedett szabály (0 közvetlen, 1 kis barát, 2 nagy barát, 3 vegyes).
   * o.allow: csak ezek a tagok; o.learned: a legfelső szabályt csak ezekkel a tagokkal szabad használni;
   * o.neu: az óra új tagjai (ezekből legalább o.need darab kell).
   */
  function series(rank, terms, digits, maxTotal, o = {}) {
    const rnd = o.rng || Math.random;
    const lo = digits === 1 ? 1 : 10, hi = digits === 1 ? 9 : 99;
    const allow = o.allow ? new Set(o.allow) : null, learned = o.learned ? new Set(o.learned) : null, neu = o.neu ? new Set(o.neu) : null;
    const startHi = Math.min(maxTotal, digits === 1 ? (maxTotal > 9 ? 30 : 9) : 99);
    const need = o.need ?? ((rank > 0 || neu) ? 2 : 0);
    for (let attempt = 0; attempt < 800; attempt++) {
      let total = lo + Math.floor(rnd() * (startHi - lo + 1));
      const seq = [total]; let hits = 0, ok = true;
      for (let k = 1; k < terms; k++) {
        const cands = [];
        for (let n = lo; n <= hi; n++) for (const s of [1, -1]) {
          const term = s * n, nt = total + term;
          if (nt < 0 || nt > maxTotal || (allow && !allow.has(term))) continue;
          const mx = termRank(total, term);
          if (mx > rank) continue;
          if (rank > 0 && mx === rank && learned && !learned.has(term)) continue;
          const isT = neu ? (neu.has(term) && (rank === 0 || mx === rank)) : (rank > 0 && mx === rank);
          cands.push([term, isT]);
        }
        if (!cands.length) { ok = false; break; }
        const target = cands.filter(c => c[1]);
        const pool = target.length && rnd() < 0.6 ? target : cands;
        const pick = pool[Math.floor(rnd() * pool.length)];
        seq.push(pick[0]); if (pick[1]) hits++; total += pick[0];
      }
      if (ok && hits >= need) return { seq, answer: total };
    }
    return null;
  }

  /** Egy feladat a konfigurációból: {k:'set',max} | {k:'seq',...} | {k:'pair',sum} */
  function genFrom(cfg, rnd = Math.random) {
    if (cfg.k === 'set') { const n = ri(rnd, cfg.min ?? 1, cfg.max); return { kind: 'set', seq: [n], answer: n }; }
    if (cfg.k === 'pair') { const a = ri(rnd, cfg.sum === 5 ? 1 : 1, cfg.sum - 1); return { kind: 'pair', a, sum: cfg.sum, answer: cfg.sum - a }; }
    const s = series(cfg.r, cfg.terms, cfg.d, cfg.max, { rng: rnd, allow: cfg.allow, learned: cfg.learned, neu: cfg.neu, need: cfg.need });
    return s ? { kind: 'seq', ...s } : { kind: 'seq', seq: [1, 1], answer: 2 };
  }
  function genSet(cfg, count, seed) {
    const rnd = mulberry32(seed), out = [], seen = new Set();
    for (let i = 0; out.length < count && i < count * 30; i++) {
      const p = genFrom(cfg, rnd), key = p.kind === 'pair' ? 'p' + p.a : p.seq.join(',');
      if (seen.has(key)) continue; seen.add(key); out.push(p);
    }
    while (out.length < count) out.push(genFrom(cfg, rnd)); // kis feladattérnél az ismétlés rendben van
    return out;
  }

  /* ---------- tanmenet: 36 heti óra (1. tanév, 0–3. szint) ---------- */
  const P = [1, 2, 3, 4, 5, 6, 7, 8, 9], N = P.map(x => -x);
  const D4 = [1, 2, 3, 4], ND4 = [-1, -2, -3, -4], S5 = [...D4, ...ND4, 5, -5];

  /*
   * n: hét; lv: szint; st: lépcső (0 kézzel, 1 árnyék-abakusz, 2 csukott szem, 3 villanó számok);
   * kind: új | gyak | felm | gála; t: cím; kid: amit a gyereknek felolvasunk; goal/steps/crit: a szülőnek;
   * exv: bemutató példa (első szám, majd tagok); cls: a feladatok generátora;
   * flash: villanó számok (darab, jegyszám, mp/szám) vagy gyöngyfotó ({photo: mp, max});
   * pair: barátpárok (5 vagy 10).
   */
  const LESSONS = [
    // ---- A: Ismerkedés
    { n: 1, lv: 0, st: 0, kind: 'új', t: 'A gyöngyház: az Egyesek', kid: 'A szoroban egy gyöngyház. Lent négy Egyes lakik. Csak az a gyöngy számít, amelyik a lécnél van. A hüvelykujjad tolja fel őket.', goal: 'A szoroban részei; 0–4 kirakása csak az alsó gyöngyökkel.', steps: ['Mese: a szoroban egy ház. A földszinten négy Egyes lakik, és csak az számít, aki kijött a léchez.', 'Tartás és törlés: a szoroban vízszintesen fekszik; törléskor a mutatóujjal végighúzunk a léc alatt.', 'A szülő mond egy számot 0 és 4 között, a gyerek kirakja a hüvelykujjával, majd együtt ellenőrzik.'], exv: [3, 1, 4], flash: { photo: 2, max: 4 }, cls: { k: 'set', max: 4 }, crit: '0–4 hibátlan kirakása és leolvasása, ránézésre, számolás nélkül.' },
    { n: 2, lv: 0, st: 0, kind: 'új', t: 'Az Ötös a felső emeleten', kid: 'Fent, az emeleten lakik az Ötös. Ha lehozod a léchez, öt az értéke. A mutatóujjad mozgatja. A hat, hét, nyolc és kilenc: az Ötös lent, mellé jönnek az Egyesek.', goal: '5–9 kirakása: az Ötös és az Egyesek együtt.', steps: ['Az Ötös a felső emeleten lakik; a mutatóujj hozza le a léchez.', '6, 7, 8, 9: az Ötös lent van, mellé jönnek az Egyesek („öt meg kettő az hét”).', 'Csippentés: a 6–9 kirakásakor a hüvelyk- és mutatóujj egyszerre dolgozik.'], exv: [5, 7, 9], flash: { photo: 2, max: 9 }, cls: { k: 'set', max: 9 }, crit: '0–9 hibátlan kirakása, a 6–9 csippentéssel.' },
    { n: 3, lv: 0, st: 0, kind: 'új', t: 'Kétjegyű számok', kid: 'A pöttyös rúd az egyesek helye. Tőle balra lakik a tizes rúd. Kétjegyű számnál először a tizest rakjuk ki, aztán az egyest.', goal: '0–99 kirakása, a tizes és az egyes rúd.', steps: ['A pöttyös rúd az egyes rúd; tőle balra lakik a tizes.', 'Kétjegyű számot balról jobbra rakunk ki: előbb a tizes, aztán az egyes.', 'Számolvasás: a szülő kirak, a gyerek hangosan mondja.'], exv: [46, 72], flash: { photo: 2, max: 99 }, cls: { k: 'set', min: 10, max: 99 }, crit: '10 kétjegyű szám kirakása 60 mp alatt, hibátlanul.' },
    { n: 4, lv: 0, st: 3, kind: 'gyak', t: 'Gyöngyfotó', kid: 'Ma fényképezünk a szemünkkel! Egy pillanatra megmutatom a gyöngyöket, aztán eltakarom. Te rakd ki ugyanazt!', goal: 'A belső abakuszkép első lépései.', steps: ['Gyöngyfotó egyre rövidebb villanással: 2 mp → 1 mp.', 'Fordított irány: a gyerek kirak egy számot, a szülő csukott szemmel „megnézi”, aztán megmondja.', 'Mi változott? Két kép közti egy gyöngynyi különbség megtalálása.'], exv: [58], flash: { photo: 1, max: 99 }, cls: { k: 'set', min: 10, max: 99 }, photo: true, crit: 'Kétrudas gyöngyfotó 1 mp-es villanásból, legalább 90%.' },
    // ---- B: Közvetlen számolás, golyóváltás nélkül
    { n: 5, lv: 1, st: 0, kind: 'új', t: 'Hozzáadás az Egyesekkel', kid: 'Most már számolunk! Hozzáadásnál a hüvelykujjad feltol annyi Egyest, amennyit mondok. Mindig mondd ki hangosan: például kettő hozzá!', goal: 'Összeadás 0–4 között: csak alsó gyöngyök mozognak.', steps: ['Az összeg sosem több 4-nél, így az Ötös végig fent pihen.', 'Mozdulat és szó együtt: „kettő hozzá” – a hüvelykujj két gyöngyöt tol fel.', 'Előbb a szülő diktál lassan, aztán a gyerek magának.'], exv: [1, 2], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 3, d: 1, max: 4, allow: D4 }, crit: '3 tagú sorok 0–4 között, hibátlanul.' },
    { n: 6, lv: 1, st: 0, kind: 'új', t: 'Elvétel az Egyesekkel', kid: 'Elvételnél a mutatóujjad húzza le az Egyeseket a lécről. Mondd ki: például három el!', goal: 'Kivonás 0–4 között; vegyes sorok.', steps: ['Elvételnél a mutatóujj húzza le a gyöngyöt a lécről.', 'Minden tag előtt kimondjuk: hozzá vagy el?', 'Ellenőrzés: a sor végén a gyerek leolvassa és kimondja az eredményt.'], exv: [4, -3], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 4, d: 1, max: 4, allow: [...D4, ...ND4], neu: ND4 }, crit: '4 tagú sorok 0–4 között, legalább 90%.' },
    { n: 7, lv: 1, st: 0, kind: 'új', t: 'Az Ötös: öt hozzá, öt el', kid: 'Öt hozzá: a mutatóujjad lehozza az Ötöst. Öt el: a mutatóujjad felviszi. Az Egyesekhez ilyenkor nem nyúlunk.', goal: 'Az Ötös mozgatása, miközben az Egyesek maradnak.', steps: ['+5: a mutatóujj lehozza az Ötöst; az alsó gyöngyökhöz nem nyúlunk.', '−5: a mutatóujj felviszi az Ötöst.', 'Vegyes sor: +1…+4, −1…−4 és ±5 – mindig van elég hely, váltásra nincs szükség.'], exv: [2, 5], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 4, d: 1, max: 9, allow: S5, neu: [5, -5] }, crit: 'Az Ötöst mozgató sorok legalább 90%-kal.' },
    { n: 8, lv: 1, st: 0, kind: 'új', t: 'Csippentés: hat, hét, nyolc, kilenc hozzá', kid: 'Hat hozzá: öt és egy egyszerre! A mutatóujj lehozza az Ötöst, a hüvelykujj feltol egy Egyest. Egyetlen csippentés.', goal: 'Az Ötös és az Egyesek egyszerre a léchez.', steps: ['+6 = öt és egy egyszerre: a mutatóujj le, a hüvelykujj fel – egy mozdulat.', 'Csak üres vagy majdnem üres rúdra adunk 6–9-et (pl. 2 + 6), így nem kell váltani.', 'Lassú, kimondott mozdulatok: „hat hozzá: öt és egy”.'], exv: [2, 6], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 4, d: 1, max: 9, allow: [...S5, 6, 7, 8, 9], neu: [6, 7, 8, 9], need: 1 }, crit: 'A +6…+9 csippentéssel, legalább 90%-kal.' },
    { n: 9, lv: 1, st: 0, kind: 'új', t: 'Fordított csippentés', kid: 'Hat el: az Ötös és egy Egyes egyszerre megy el a léctől. Ez a fordított csippentés.', goal: 'Az Ötös és az Egyesek egyszerre el.', steps: ['−6 = öt és egy el: a mutatóujj fel is, le is – egy mozdulat.', 'Csak ott veszünk el 6–9-et, ahol az Ötös és elég Egyes lent van (pl. 8 − 6).', 'Tükörpárok: 2 + 6 = 8, majd 8 − 6 = 2.'], exv: [8, -6], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 4, d: 1, max: 9, neu: [-6, -7, -8, -9] }, crit: 'A −6…−9 legalább 90%-kal.' },
    { n: 10, lv: 1, st: 1, kind: 'gyak', t: 'Árnyék-abakusz', kid: 'Ma a levegőben számolunk! Az ujjaid ugyanúgy mozognak, mintha ott lenne a szoroban. A végén rakd ki, mennyi lett.', goal: 'Ugyanazok a mozdulatok szoroban nélkül, a levegőben.', steps: ['Egy sor kézzel, ugyanaz a sor a levegőben – az ujjak ugyanazt csinálják.', 'Aki elveszíti a fonalat, visszatér a szorobanhoz; ez nem kudarc.', 'A gyorsabbak 5 tagú sorokat kapnak.'], exv: [1, 7], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 5, d: 1, max: 9 }, crit: '5 tagú közvetlen sor árnyék-abakusszal, legalább 90%.' },
    { n: 11, lv: 1, st: 0, kind: 'gyak', t: 'Két rúd', kid: 'Most két rúdon számolunk. Először a tizes rúdon, aztán a pöttyös egyes rúdon. Mindkettőn ugyanazok a mozdulatok.', goal: 'Kétjegyű tagok, golyóváltás nélkül.', steps: ['Balról jobbra: előbb a tizesek, aztán az egyesek.', 'Minden rúdon ugyanaz a két kérdés: van hely? van mit elvenni?', 'Páros munka: a szülő diktál, a gyerek számol, aztán csere.'], exv: [52, 31], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 4, d: 2, max: 99 }, crit: '4 tagú kétjegyű közvetlen sorok legalább 90%-kal.' },
    { n: 12, lv: 1, st: 2, kind: 'felm', t: 'Felmérő: közvetlen számolás', kid: 'Ma megmutatod, mit tudsz! Csukd be a szemed, figyeld a hangomat, és számolj a fejedben. A végén rakd ki az eredményt.', goal: 'Stabil-e az alap? Csak az léphet a golyóváltásra, akinek igen.', steps: ['10 közvetlen sor egyénileg, a saját lépcsőjén.', 'Villanó számok: 3 egyjegyű szám, 2 mp.', 'Aki nem érte el a 90%-ot, még gyakorolja a közvetlen sorokat, de szóban már kezdheti az ötös párokat.'], exv: [3, 5], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 5, d: 1, max: 9 }, crit: '5 tagú sor 30 mp alatt, legalább 90%, két egymást követő alkalommal (1. szint feltétele).' },
    // ---- C: Kis barátok – golyóváltás az Ötössel, egyenként
    { n: 13, lv: 2, st: 0, kind: 'gyak', t: 'Ötös barátok', kid: 'Ma barátokat keresünk! Két szám akkor barát, ha együtt öt. Egy és négy: együtt öt! Kettő és három: együtt öt!', goal: 'Az ötös párok fejből, mielőtt a szorobanon váltanánk.', steps: ['Mondóka: „1 és 4, 2 és 3 – együtt mindig öt!”', 'Kéz-játék: egy kézen 5 ujj; ha 3 fel van emelve, mennyi van lent? (2)', 'A szorobanon ma még csak közvetlen sorok – a párokat szóban gyakoroljuk.'], pair: 5, flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 0, terms: 5, d: 1, max: 9 }, crit: 'Minden ötös pár 2 mp-en belül, szóban.' },
    { n: 14, lv: 2, st: 0, kind: 'új', t: 'Az első váltás: négy hozzá', kid: 'Négy meg négy. De csak egy szabad Egyes van! Ilyenkor az Ötös segít: öt hozzá, egy el. Ezt mondd ki minden alkalommal!', goal: 'Ha nincs elég Egyes, az Ötös segít: „öt hozzá, egy el”.', steps: ['Probléma: 4 + 4 – csak egy szabad Egyes van, de négy kellene.', 'Megoldás: lejön az Ötös (öt hozzá), és mivel csak négyet akartunk, egyet elveszünk (egy el).', 'Az egész héten csak +4-et gyakorolunk: lassan, hangosan, kézzel.'], exv: [4, 4], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 4, d: 1, max: 9, learned: [4], neu: [4] }, crit: 'A +4 váltás hibátlan kimondása és mozdulata, legalább 90%.' },
    { n: 15, lv: 2, st: 1, kind: 'gyak', t: 'Négy hozzá – gyakorlás', kid: 'Gyakoroljuk a négy hozzá váltást: öt hozzá, egy el. Most a levegőben is próbáld ki az ujjaddal!', goal: 'A +4 váltás automatikussá válik.', steps: ['Váltástérkép: melyik számon kell váltani +4-nél? (1, 2, 3, 4) – és melyiken nem? (0, 5)', 'Árnyék-abakusz: a +4 váltás a levegőben, kimondással.', 'Hibavadászat: a szülő szándékosan rosszul mozdít, a gyerek kiszúrja.'], exv: [2, 4], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [4], neu: [4] }, crit: 'A +4 sorok árnyék-abakusszal, legalább 90%.' },
    { n: 16, lv: 2, st: 0, kind: 'új', t: 'Kis barát: három hozzá', kid: 'A három barátja a kettő. Ha nincs elég Egyes: öt hozzá, kettő el!', goal: '„Öt hozzá, kettő el.”', steps: ['A 3 barátja a 2. Probléma: 3 + 3 – csak egy szabad Egyes van.', '+3: öt hozzá, kettő el. Ugyanaz a mozdulatminta, mint a +4-nél.', 'Vegyes sor +4-gyel és +3-mal: a gyerek minden tag előtt eldönti, kell-e váltás.'], exv: [3, 3], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [4, 3], neu: [3] }, crit: 'A +3 és +4 váltás legalább 90%-kal.' },
    { n: 17, lv: 2, st: 0, kind: 'új', t: 'Kis barát: kettő és egy hozzá', kid: 'Kettő hozzá: öt hozzá, három el. Egy hozzá: öt hozzá, négy el. Ezek ritkán kellenek, ezért figyelj jól!', goal: '„Öt hozzá, három el” és „öt hozzá, négy el”.', steps: ['+2 csak a 3-on és a 4-en kér váltást; +1 csak a 4-en.', 'A ritka esetekre külön figyelünk: 4 + 1 = 5 – öt hozzá, négy el.', 'Mind a négy hozzáadó barát egy táblán: ki melyik számon segít?'], exv: [4, 2], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: D4, neu: [2, 1] }, crit: 'A +1 és +2 váltás legalább 90%-kal.' },
    { n: 18, lv: 2, st: 1, kind: 'gyak', t: 'Hozzáadó kis barátok', kid: 'Mind a négy hozzáadó kis barát jön! Mondd ki mindig, mit csinálsz. Utána a levegőben is próbáld!', goal: 'Mind a négy hozzáadó váltás biztosan, árnyékkal is.', steps: ['Gyors kérdések: „3 + 4?” – „öt hozzá, egy el, hét!”', 'Egy sor kézzel, ugyanaz árnyék-abakusszal.', 'Aki stabil, csukott szemmel próbál egy 3 tagú sort.'], exv: [1, 4], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: D4, neu: D4 }, crit: 'Hozzáadó kis barátok árnyékkal, legalább 90%.' },
    { n: 19, lv: 2, st: 0, kind: 'új', t: 'Elvevő váltás: négy el', kid: 'Hét meg négy el. De csak két Egyes van lent! Ilyenkor: öt el, egy hozzá.', goal: '„Öt el, egy hozzá.”', steps: ['Probléma: 7 − 4 – csak két Egyes van lent, de négyet kellene elvenni.', 'Megoldás: felmegy az Ötös (öt el), és mivel csak négyet akartunk, egyet visszaadunk (egy hozzá).', 'Tükörpár: 3 + 4 = 7, majd 7 − 4 = 3.'], exv: [7, -4], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [...D4, -4], neu: [-4] }, crit: 'A −4 váltás legalább 90%-kal.' },
    { n: 20, lv: 2, st: 0, kind: 'új', t: 'Kis barát: három el', kid: 'Hat meg három el. Csak egy Egyes van lent! Ilyenkor: öt el, kettő hozzá.', goal: '„Öt el, kettő hozzá.” Például 6 − 3.', steps: ['Probléma: 6 − 3 – csak egy Egyes van lent.', '−3: öt el, kettő hozzá → 3.', 'Váltástérkép: −3-nál az 5, 6, 7 kér váltást; a 3, 4, 8, 9 nem.'], exv: [6, -3], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [...D4, -4, -3], neu: [-3] }, crit: 'A −3 és −4 váltás legalább 90%-kal.' },
    { n: 21, lv: 2, st: 0, kind: 'új', t: 'Kis barát: kettő és egy el', kid: 'Kettő el: öt el, három hozzá. Egy el: öt el, négy hozzá. Öt meg egy el az négy: ez a legmeglepőbb!', goal: '„Öt el, három hozzá” és „öt el, négy hozzá”.', steps: ['−2 csak az 5-ön és a 6-on kér váltást; −1 csak az 5-ön.', '5 − 1 = 4: öt el, négy hozzá – a legmeglepőbb váltás, külön gyakoroljuk.', 'Mind a négy elvevő barát egy táblán.'], exv: [6, -2], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [...D4, ...ND4], neu: [-2, -1] }, crit: 'A −1 és −2 váltás legalább 90%-kal.' },
    { n: 22, lv: 2, st: 1, kind: 'gyak', t: 'Elvevő kis barátok', kid: 'Mind a négy elvevő kis barát jön! Mondd ki mindig, mit csinálsz. Utána a levegőben is próbáld!', goal: 'Mind a négy elvevő váltás biztosan.', steps: ['Gyors kérdések: „6 − 3?” – „öt el, kettő hozzá, három!”', 'Egy sor kézzel, ugyanaz árnyék-abakusszal.', 'Hibanapló: a szülő felírja, melyik váltásnál bizonytalan a gyerek.'], exv: [5, -1], flash: { count: 3, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9, learned: [...D4, ...ND4], neu: ND4 }, crit: 'Elvevő kis barátok árnyékkal, legalább 90%.' },
    { n: 23, lv: 2, st: 1, kind: 'gyak', t: 'Minden kis barát', kid: 'Most keverednek a kis barátok: hozzá és el is. Minden szám előtt gondold végig: kell váltani, vagy nem?', goal: 'Hozzáadó és elvevő váltás ugyanabban a sorban.', steps: ['Tükörpárok sorban: +4/−4, +3/−3, +2/−2, +1/−1.', 'A gyerek minden tag előtt kimondja: közvetlen vagy váltás?', 'Diktálás egyenletes tempóban.'], exv: [4, 3], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9 }, crit: 'Vegyes kis barátos sorok legalább 90%-kal.' },
    { n: 24, lv: 2, st: 2, kind: 'gyak', t: 'Csukott szemmel', kid: 'Ma csukott szemmel számolunk! Képzeld el a gyöngyöket, és mozgasd az ujjadat. Én mondom a számokat.', goal: 'A váltás a belső képen is megy.', steps: ['Rövid, 3 tagú sorok csukott szemmel, ujjmozgással.', 'Aki elveszíti a képet, kinyitja a szemét és árnyékkal folytatja.', 'Fokozatosan 4, majd 5 tag.'], exv: [6, -3], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 4, d: 1, max: 9 }, crit: '4 tagú kis barátos sor csukott szemmel, legalább 90%.' },
    { n: 25, lv: 2, st: 0, kind: 'gyak', t: 'Két rúd, kis barátokkal', kid: 'A váltás a tizes rúdon is ugyanúgy megy. Először a tizes rúdon számolj, aztán az egyes rúdon.', goal: 'A váltás a tizes rúdon is ugyanaz.', steps: ['23 + 42: a tizes rúdon 2 + 4 → öt hozzá, egy el.', 'Balról jobbra: minden rúdon külön döntünk.', 'Kezdés előtt ujjal megmutatjuk az egyes-rúd pöttyét.'], exv: [23, 42], flash: { count: 3, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 3, d: 2, max: 99 }, crit: '3 tagú kétjegyű sorok legalább 90%-kal.' },
    { n: 26, lv: 2, st: 2, kind: 'felm', t: 'Felmérő: kis barátok', kid: 'Ma megmutatod, mit tudsz a kis barátokkal! Csukd be a szemed, figyeld a hangomat. A végén rakd ki az eredményt.', goal: 'Stabil-e az Ötös-váltás? Erre épül minden további szabály.', steps: ['10 sor egyénileg, a saját lépcsőjén.', 'Villanó számok: 4 szám, 1,5 mp.', 'Aki nem érte el a 90%-ot, a tízes párokat szóban tanulja, de a szorobanon még kis barátokat gyakorol.'], exv: [2, 4], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9 }, crit: '5 tagú sor 25 mp alatt, legalább 90%, két egymást követő alkalommal (2. szint feltétele).' },
    // ---- D: Nagy barátok
    { n: 27, lv: 3, st: 0, kind: 'gyak', t: 'Tízes barátok', kid: 'Új barátok jönnek: azok, akik együtt tízet adnak. Egy és kilenc. Kettő és nyolc. Három és hét. Négy és hat. Öt és öt.', goal: 'A tízes párok fejből, a szorobanon még kis barátok.', steps: ['Tízes párok: 1–9, 2–8, 3–7, 4–6, 5–5 – kártyázás.', 'Két kéz, tíz ujj: ha 7 fel van emelve, mennyi van lent? (3)', 'A szorobanon ma kis barátos ismétlő sorok.'], pair: 10, flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 1, terms: 5, d: 1, max: 9 }, crit: 'Minden tízes pár 2 mp-en belül, szóban.' },
    { n: 28, lv: 3, st: 0, kind: 'új', t: 'Nagy barát: kilenc és nyolc hozzá', kid: 'Ha a rúdon nincs hely, a szomszéd tizes rúd segít! Kilenc hozzá: tíz fel, egy el. Nyolc hozzá: tíz fel, kettő el.', goal: 'A szomszéd rúd segít: „tíz fel, … el”.', steps: ['Ha a rúdon nincs hely: a tizes rúdon egyet fel, itt a barátot el.', '+9: „tíz fel, egy el”; +8: „tíz fel, kettő el”.', 'Mondás közben a tizes rúdra mutatunk – így nem marad ki.'], exv: [6, 9], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 4, d: 1, max: 99, learned: [9, 8], neu: [9, 8] }, crit: 'A +9 és +8 sorok legalább 90%-kal, kézzel.' },
    { n: 29, lv: 3, st: 0, kind: 'új', t: 'Nagy barát: hét, hat, öt hozzá', kid: 'Hét hozzá: tíz fel, három el. Hat hozzá: tíz fel, négy el. Öt hozzá: tíz fel, öt el.', goal: 'A nagy barát hozzáadás folytatása.', steps: ['+7: tíz fel, három el; +6: tíz fel, négy el; +5: tíz fel, öt el.', 'A „+5: tíz fel, öt el” a felső gyöngyöt mozgatja.', 'Hibakeresés: az egyik mondja, a másik csak mozgat.'], exv: [8, 7], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99, learned: [9, 8, 7, 6, 5], neu: [7, 6, 5] }, crit: 'Hozzáadó nagy barátok (+5…+9) legalább 90%-kal.' },
    { n: 30, lv: 3, st: 0, kind: 'új', t: 'Nagy barát: négy, három, kettő, egy hozzá', kid: 'A kis számoknál is kellhet a tizes rúd. Kilenc meg három: tíz fel, hét el. Mindig így gondolkodj: van hely? Segít az Ötös? Ha nem, jön a tizes!', goal: 'Minden hozzáadó nagy barát.', steps: ['A kis számoknál is kellhet a tizes: 9 + 3 → tíz fel, hét el.', 'Döntési sorrend: van hely? → kis barát? → nagy barát.', 'Árnyék-abakusz a már biztos szabályokkal.'], exv: [9, 3], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99, learned: P, neu: D4 }, crit: 'Minden hozzáadó nagy barát legalább 90%-kal.' },
    { n: 31, lv: 3, st: 1, kind: 'gyak', t: 'Hozzáadó nagy barátok', kid: 'Gyakoroljuk a tíz fel lépést! Mondd ki mindig hangosan. Utána a levegőben is próbáld!', goal: 'A „tíz fel” automatikussá válik.', steps: ['Gyors kérdések: „8 + 7?” – „tíz fel, három el, tizenöt!”', 'Egy sor kézzel, ugyanaz árnyék-abakusszal.', 'Hibanapló: melyik nagy barátnál bizonytalan?'], exv: [7, 8], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99, learned: P, neu: P }, crit: 'Hozzáadó nagy barátok árnyékkal, legalább 90%.' },
    { n: 32, lv: 3, st: 0, kind: 'új', t: 'Nagy barát: kilenctől ötig el', kid: 'Ha nincs mit elvenni, a tizes rúdról veszünk el egyet, és itt visszaadjuk a barátot. Kilenc el: tíz el, egy hozzá.', goal: '„Tíz el, … hozzá.”', steps: ['Ha nincs mit elvenni: a tizes rúdon egyet el, itt a barátot hozzá.', '−9: tíz el, egy hozzá; −8: tíz el, kettő hozzá …', 'Tükörpárok: +9 és −9 egymás után – visszajutunk a kiindulásra.'], exv: [12, -9], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99, learned: [...P, -9, -8, -7, -6, -5], neu: [-9, -8, -7, -6, -5] }, crit: 'A −5…−9 nagy barátok legalább 90%-kal.' },
    { n: 33, lv: 3, st: 0, kind: 'új', t: 'Nagy barát: négytől egyig el', kid: 'Négy el: tíz el, hat hozzá. Egy el: tíz el, kilenc hozzá. Most már minden nagy barátot ismersz!', goal: 'Minden nagy barát.', steps: ['−4: tíz el, hat hozzá; −1: tíz el, kilenc hozzá.', 'Mind a 18 nagy barát a szabálytérképen.', 'Rövid sorok, kézzel, kimondva.'], exv: [13, -4], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99, learned: [...P, ...N], neu: ND4 }, crit: 'Minden nagy barát legalább 90%-kal, kézzel.' },
    { n: 34, lv: 3, st: 2, kind: 'gyak', t: 'Nagy barátok csukott szemmel', kid: 'Minden eddigi szabály jön, vegyesen. Csukd be a szemed, képzeld el a gyöngyöket, és figyeld a hangomat!', goal: 'Minden eddigi szabály vegyesen, árnyékkal és csukott szemmel.', steps: ['Állomások: kézi sor, árnyék-sor, csukott szemes sor, villanó számok.', '5 percenként állomásváltás.', 'A hibanapló alapján a gyerek választ szabályt.'], exv: [15, -7], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99 }, crit: 'Vegyes sorok árnyékkal, legalább 90%.' },
    { n: 35, lv: 3, st: 2, kind: 'felm', t: 'Év végi felmérő', kid: 'Ez az év nagy próbája! Minden eddigi szabály előjön. Nyugodtan, lassan: a pontosság a fontos, nem a gyorsaság.', goal: 'Az év eredménye; ajánlás a 2. tanévre.', steps: ['10 sor egyénileg; minden eddigi szabály előfordul.', 'Villanó számok: 4 szám, 1,5 mp.', 'Átviteli teszt: iskolai fejszámolós feladatok – mennyit hasznosít a tudásból?'], exv: [7, 8], flash: { count: 4, d: 1, sec: 1.5 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99 }, crit: '5 tagú sor 25 mp alatt, legalább 90% (3. szint feltétele).' },
    { n: 36, lv: 3, st: 0, kind: 'gála', t: 'Gyöngyszem-gála', kid: 'Ünnepelünk! Egész évben ügyesen dolgoztál. Mutasd meg a családnak, mit tudsz, és megkapod az oklevelet!', goal: 'Ünnepi záróalkalom: bemutató, oklevél, nyári terv.', steps: ['Bemutató a családnak: a gyerek a kedvenc feladattípusát mutatja meg.', 'Oklevél a saját fejlődésről (nyomtatható).', 'Nyári terv: heti 3 × 10 perc, hogy ősszel ne kelljen újrakezdeni.'], exv: [8, 7], flash: { count: 3, d: 1, sec: 2 }, cls: { k: 'seq', r: 2, terms: 5, d: 1, max: 99 }, crit: 'Nincs: ma mindenki ünnepel.' },
  ];

  const TERMS = [
    { t: 'Ismerkedés', from: 1, to: 4, c: 'sky' },
    { t: 'Közvetlen számolás', from: 5, to: 12, c: 'indigo' },
    { t: 'Kis barátok', from: 13, to: 26, c: 'jade' },
    { t: 'Nagy barátok', from: 27, to: 36, c: 'coral' },
  ];
  const termOf = (n) => TERMS.find(t => n >= t.from && n <= t.to);

  const PARENT = {
    0: 'A héten a szorobannal ismerkedünk. Kérdezgesse a gyereket: „Mutasd meg a 7-et!” Nem kell javítani, csak figyelni, kijön-e a léchez a megfelelő gyöngy.',
    1: 'A héten egyszerű összeadás és kivonás a téma, golyóváltás nélkül – a feladatok úgy készülnek, hogy mindig legyen elég gyöngy. Figyeljen arra, hogy a gyerek kimondja a mozdulatot („kettő hozzá”).',
    2: 'A héten a kis barátok, vagyis az Ötös-váltás a téma (pl. 4 + 4: öt hozzá, egy el). Ez az első igazán nehéz lépés, ezért lassan haladunk. Segít, ha vacsoránál kérdezgeti: „A 3 barátja?” – „2!”',
    3: 'A héten a nagy barátok (tízes párok) a téma. A legtöbb hiba abból adódik, hogy a tizes rúd kimarad – kérje, hogy mondja ki: „tíz fel”.',
  };

  const GOLDEN = [
    'Napi 10–15 perc, mindig ugyanakkor.',
    'Álljatok meg, amíg még jó.',
    'A mozdulat a lényeg, nem a válasz.',
    'Számolj magadban tízig, mielőtt segítesz.',
    'Hiba után kérdezz, ne javíts.',
    'Az igyekezetet dicsérd.',
    'Egy hét lehet két hét is.',
    'A szülőnek sem kell előre tudnia az anyagot.',
  ];

  const STAGES = [
    { t: 'Kézzel', d: 'A szorobanon számol, és hangosan mondja a szabályt.' },
    { t: 'Árnyék-abakusz', d: 'Szoroban nélkül, nyitott szemmel, a levegőben végzi ugyanazokat az ujjmozdulatokat.' },
    { t: 'Csukott szem', d: 'Csukott szemmel, ujjmozgással, a belső képre figyelve számol, diktálásra.' },
    { t: 'Villanó számok', d: 'Villanó számok a képernyőn (anzan).' },
  ];

  /** Ennyi rúd kell egy óra feladataihoz (a pöttyös egyes rúd mindig a jobb szélső). */
  function rodsFor(L) {
    const max = L.cls.max;
    return max > 9 ? 2 : 1;
  }

  /** Egy feladat tagjainak kimondható szövege. */
  function termSay(term, first) {
    if (first) return `Rakd ki: ${term}.`;
    return term > 0 ? `${term} hozzá.` : `${Math.abs(term)} el.`;
  }
  /** A villanó sorok generátora: rövidebb sor, ezért elég egyszer előfordulnia az új szabálynak. */
  const flashCfg = (L) => ({ ...L.cls, terms: L.flash.count, need: (L.cls.r > 0 || L.cls.neu) ? 1 : 0 });
  const termText = (term, first) => first ? String(term) : (term > 0 ? '+ ' + term : MINUS + ' ' + Math.abs(term));

  return {
    MINUS, WORD, RANK, TYPE_NAME, LESSONS, TERMS, PARENT, GOLDEN, STAGES,
    digitStep, applyTerm, termRank, ruleFor, explainTerm, describeDigit,
    series, genFrom, genSet, mulberry32, rodsFor, termSay, termText, termOf, flashCfg,
  };
});
