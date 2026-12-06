// A Gyöngyszem-motor ellenőrzése: minden óra minden generált feladata betartja-e a módszer szabályait.
// Futtatás: node tools/test_gyongyszem.mjs   (a GitHub Actions is futtatja)
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const GY = require('../web/gyongyszem/engine.js');

let fails = 0;
const fail = (msg) => { fails++; console.error('HIBA: ' + msg); };
const RUNS = 300;

// 1) A szabályosztályozás és a levezetés egymással és a számtannal is egyezik
for (let v = 0; v <= 9; v++) for (let n = 1; n <= 9; n++) for (const add of [true, false]) {
  const total = 10 + v, term = add ? n : -n;
  const ex = GY.explainTerm(total, term);
  if (ex.end !== total + term) fail(`levezetés: ${total} ${term} → ${ex.end}`);
  if (ex.rods[0].type !== GY.digitStep(v, n, add)[0]) fail(`típus: ${v} ${term}`);
}
// Ismert példák a módszerből
const expect = [[4, 4, 'small', 'öt hozzá, egy el'], [6, -3, 'small', 'öt el, kettő hozzá'], [8, 7, 'big', 'tíz fel, három el'],
  [12, -9, 'big', 'tíz el, egy hozzá'], [5, 6, 'mixed', 'tíz fel, öt el, egy hozzá'], [2, 6, 'direct', 'hat hozzá']];
for (const [a, t, type, say] of expect) {
  const r = GY.explainTerm(a, t).rods[0];
  if (r.type !== type || r.say !== say) fail(`példa ${a} ${t}: ${r.type} „${r.say}” (várt: ${type} „${say}”)`);
}

// 2) Óránként: generált feladatok
const lastLessonBefore = 13; // a 14. hét előtt nincs golyóváltás
for (const L of GY.LESSONS) {
  if (L.n !== GY.LESSONS.indexOf(L) + 1) fail(`sorszám: ${L.n}`);
  const c = L.cls;
  // bemutató példa
  if (L.exv) {
    if (c.k === 'set') { for (const v of L.exv) if (v < (c.min || 0) || v > c.max) fail(`${L.n}. hét: példa ${v} kívül esik`); }
    else {
      let tot = L.exv[0];
      for (const t of L.exv.slice(1)) {
        const r = GY.termRank(tot, t);
        if (r > c.r) fail(`${L.n}. hét: a példa (${L.exv.join(', ')}) nehezebb szabályt kér, mint az óra`);
        if (L.n <= lastLessonBefore && r > 0) fail(`${L.n}. hét: a példában golyóváltás van (${L.exv.join(', ')})`);
        tot += t;
        if (tot < 0 || tot > c.max) fail(`${L.n}. hét: a példa kilép a tartományból`);
      }
    }
  }
  for (let i = 0; i < RUNS; i++) {
    const p = GY.genFrom(c, GY.mulberry32(L.n * 7919 + i));
    if (p.kind === 'set') { if (p.answer < (c.min || 0) || p.answer > c.max) fail(`${L.n}. hét: szám tartományon kívül: ${p.answer}`); continue; }
    let tot = p.seq[0], newHits = 0;
    if (tot < 0 || tot > c.max) fail(`${L.n}. hét: kezdőszám ${tot}`);
    for (const t of p.seq.slice(1)) {
      const types = GY.applyTerm(tot, t), r = Math.max(...types.map(x => GY.RANK[x]));
      if (r > c.r) fail(`${L.n}. hét: tiltott szabály (${types}) a ${p.seq.join(', ')} sorban`);
      if (L.n <= lastLessonBefore && r > 0) fail(`${L.n}. hét: golyóváltás a ${p.seq.join(', ')} sorban`);
      if (c.allow && !c.allow.includes(t)) fail(`${L.n}. hét: nem engedett tag ${t}`);
      if (c.r > 0 && r === c.r && c.learned && !c.learned.includes(t)) fail(`${L.n}. hét: még nem tanult tag ${t} a legfelső szabállyal`);
      if (c.neu && c.neu.includes(t)) newHits++;
      tot += t;
      if (tot < 0 || tot > c.max) fail(`${L.n}. hét: részösszeg tartományon kívül (${tot})`);
      if (c.d === 1 && Math.abs(t) > 9) fail(`${L.n}. hét: kétjegyű tag egyjegyű órán`);
    }
    if (tot !== p.answer) fail(`${L.n}. hét: rossz végeredmény`);
    if (p.seq.length !== c.terms) fail(`${L.n}. hét: tagszám ${p.seq.length} (várt ${c.terms}) – a generátor nem talált sort`);
  }
  // villanó számok konfigurációja is generálható legyen
  if (L.flash && L.flash.count) {
    const fc = GY.flashCfg(L);
    for (let i = 0; i < 50; i++) { const p = GY.genFrom(fc, GY.mulberry32(i + 99)); if (p.seq.length !== L.flash.count) fail(`${L.n}. hét: villanó sor nem generálható`); }
  }
}
if (fails) { console.error(`\n${fails} hiba.`); process.exit(1); }
console.log(`Gyöngyszem-motor: minden rendben (${GY.LESSONS.length} óra × ${RUNS} feladat).`);
