/*
 * Gyöngyszem – a gyerekeknek szóló alkalmazás.
 * Útvonalak (hash): #/  ·  #/het/N  ·  #/het/N/<lépés>  ·  #/jatek  ·  #/szulo  ·  #/oklevel
 * Minden utasítás felolvasható (Web Speech API, magyar hang); a haladás a böngészőben (localStorage) marad.
 */
(() => {
  'use strict';
  const { LESSONS, TERMS, PARENT, GOLDEN, STAGES, TYPE_NAME } = GY;
  const $ = (s, r = document) => r.querySelector(s);
  const h = (html) => { const t = document.createElement('template'); t.innerHTML = html.trim(); return t.content.firstElementChild; };
  const esc = (s) => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  /** Határozott névelő számnév előtt: az 1, az 5, az 50…59, az 500…, az 1000… – különben a. */
  const az = (n) => { const d = String(Math.abs(n)); return (d === '1' || d[0] === '5' || (d.length === 4 && d[0] === '1')) ? 'az ' + n : 'a ' + n; };
  const Az = (n) => { const x = az(n); return x[0].toUpperCase() + x.slice(1); };
  const cap = (t) => t[0].toUpperCase() + t.slice(1);
  const sleep = (ms) => new Promise(r => setTimeout(r, ms));
  const app = $('#app');

  /* ================= tárolás ================= */
  const KEY = 'gyongyszem.v1';
  const DEF = { p: {}, set: { auto: true, rate: 0.9, strict: true }, unlockAll: false, name: '' };
  let S;
  try { S = Object.assign(structuredClone(DEF), JSON.parse(localStorage.getItem(KEY) || '{}')); } catch { S = structuredClone(DEF); }
  S.set = Object.assign({}, DEF.set, S.set);
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { /* privát mód: csak a munkamenetig marad meg */ } };
  const st = (n) => (S.p[n] ||= { demo: false, guided: false, days: [], flash: false, best: null, passed: false });
  const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`; };
  const unlocked = (n) => n === 1 || S.unlockAll || st(n - 1).passed;
  const currentWeek = () => { for (const L of LESSONS) if (!st(L.n).passed) return L.n; return 36; };
  const passedCount = () => LESSONS.filter(L => st(L.n).passed).length;

  /* ================= felolvasás ================= */
  const Voice = {
    ok: 'speechSynthesis' in window && 'SpeechSynthesisUtterance' in window,
    voice: null, hu: false, token: 0,
    init() {
      if (!this.ok) return;
      const pick = () => {
        const vs = speechSynthesis.getVoices() || [];
        const hu = vs.filter(v => /^hu(-|_|$)/i.test(v.lang));
        // a jobb minőségű (online / természetes) hangot választjuk, ha van
        this.voice = hu.find(v => /natural|online|google/i.test(v.name)) || hu[0] || null;
        this.hu = !!this.voice;
      };
      pick();
      speechSynthesis.addEventListener?.('voiceschanged', pick);
    },
    clean(text) {
      return String(text)
        .replace(/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}\u{FE0F}]/gu, '')
        .replace(/−\s?/g, 'mínusz ').replace(/(^|\s)\+\s?(\d)/g, '$1plusz $2')
        .replace(/×/g, ' szorozva ').replace(/[„”"]/g, '').replace(/\s+/g, ' ').trim();
    },
    /** Felolvas; a visszaadott ígéret a mondat végén teljesül (vagy biztonsági időkorlát után). */
    say(text) {
      const my = ++this.token;
      document.querySelectorAll('.ibtn.speaking').forEach(b => b.classList.remove('speaking'));
      if (!this.ok || !text) return Promise.resolve();
      const t = this.clean(text);
      try { speechSynthesis.cancel(); } catch { }
      return new Promise(resolve => {
        const u = new SpeechSynthesisUtterance(t);
        u.lang = 'hu-HU'; if (this.voice) u.voice = this.voice;
        u.rate = S.set.rate; u.pitch = 1.05;
        let done = false;
        const fin = () => { if (done) return; done = true; if (my === this.token) document.querySelectorAll('.ibtn.speaking').forEach(b => b.classList.remove('speaking')); resolve(); };
        u.onend = fin; u.onerror = fin;
        setTimeout(fin, 1500 + t.length * 95 / S.set.rate); // néhány böngésző nem jelzi a végét
        try { speechSynthesis.speak(u); } catch { fin(); }
      });
    },
    stop() { this.token++; try { speechSynthesis.cancel(); } catch { } },
  };
  Voice.init();

  /* ================= hangjelzések ================= */
  let actx = null;
  function tone(freqs, dur = 0.14, type = 'sine') {
    try {
      actx ||= new (window.AudioContext || window.webkitAudioContext)();
      let t = actx.currentTime;
      for (const f of freqs) {
        const o = actx.createOscillator(), g = actx.createGain();
        o.type = type; o.frequency.value = f; g.gain.setValueAtTime(0.0001, t);
        g.gain.exponentialRampToValueAtTime(0.18, t + 0.02); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
        o.connect(g).connect(actx.destination); o.start(t); o.stop(t + dur + 0.02); t += dur * 0.9;
      }
    } catch { }
  }
  const chimeOk = () => tone([660, 880, 1175], 0.13);
  const chimeNo = () => tone([330, 262], 0.18, 'triangle');

  /* ================= szoroban ================= */
  const BEAD = 'M-30 0L-13 -11H13L30 0L13 11H-13Z';
  const GAP = 96, PADX = 58, H = 268, BEAM = 96;
  const upY = (on) => on ? BEAM - 18 : 34;
  const loY = (p, on) => on ? BEAM + 22 + 23 * p : BEAM + 22 + 23 * p + 56;
  /** Kirajzol egy szorobant; interaktív esetben a gyöngyökre koppintva lehet számot kirakni. */
  function Soroban(host, rods, { interactive = true, onChange, readout = true, maxH = 340 } = {}) {
    let vals = Array(rods).fill(0);
    const W = PADX * 2 + (rods - 1) * GAP;
    const box = h(`<div class="sb ${interactive ? '' : 'static'}"></div>`);
    let s = `<svg viewBox="0 0 ${W} ${H}" style="max-width:${Math.round(maxH * W / H)}px" role="img" aria-label="Szoroban">`;
    s += `<rect x="2" y="2" width="${W - 4}" height="${H - 4}" rx="18" fill="var(--wood)"/>`;
    s += `<rect x="12" y="12" width="${W - 24}" height="${H - 24}" rx="10" fill="var(--frame-bg)"/>`;
    for (let i = 0; i < rods; i++) {
      const x = PADX + i * GAP;
      s += `<rect class="rodhl" data-hl="${i}" x="${x - 42}" y="14" width="84" height="${H - 28}" rx="12" fill="var(--sun-soft)"/>`;
      s += `<line x1="${x}" x2="${x}" y1="12" y2="${H - 12}" stroke="var(--wood)" stroke-width="4"/>`;
    }
    s += `<rect x="12" y="${BEAM - 4}" width="${W - 24}" height="8" fill="var(--beam)"/>`;
    // a pöttyös rúd: az egyesek helye (jobb szélső)
    s += `<circle cx="${PADX + (rods - 1) * GAP}" cy="${BEAM}" r="4" fill="#fff"/>`;
    for (let i = 0; i < rods; i++) {
      const x = PADX + i * GAP;
      s += `<path class="bead" data-rod="${i}" data-k="u" d="${BEAD}"/>`;
      for (let p = 0; p < 4; p++) s += `<path class="bead" data-rod="${i}" data-k="l" data-p="${p}" d="${BEAD}"/>`;
    }
    s += '</svg>';
    box.innerHTML = s;
    const ro = readout ? h('<div class="readout" aria-live="off"></div>') : null;
    if (ro) box.appendChild(ro);
    host.appendChild(box);
    const svg = box.firstElementChild;
    const beads = [...svg.querySelectorAll('.bead')];
    function draw() {
      for (const b of beads) {
        const i = +b.dataset.rod, v = vals[i], x = PADX + i * GAP;
        let y, on;
        if (b.dataset.k === 'u') { on = v >= 5; y = upY(on); b.setAttribute('fill', on ? 'var(--coral)' : 'var(--bead-off)'); b.setAttribute('stroke', on ? '#c9442f' : 'var(--bead-off-line)'); }
        else { const p = +b.dataset.p; on = p < v % 5; y = loY(p, on); b.setAttribute('fill', on ? 'var(--jade)' : 'var(--bead-off)'); b.setAttribute('stroke', on ? '#0a7a5f' : 'var(--bead-off-line)'); }
        b.setAttribute('stroke-width', '2');
        b.style.transform = `translate(${x}px, ${y}px)`;
      }
      if (ro) ro.textContent = value();
      svg.setAttribute('aria-label', 'Szoroban: ' + value());
    }
    const value = () => Number(vals.join(''));
    if (interactive) svg.addEventListener('pointerdown', (e) => {
      const b = e.target.closest('.bead'); if (!b) return;
      e.preventDefault();
      const i = +b.dataset.rod, v = vals[i], five = v >= 5, k = v % 5;
      if (b.dataset.k === 'u') vals[i] = five ? v - 5 : v + 5;
      else { const p = +b.dataset.p; vals[i] = (five ? 5 : 0) + (p < k ? p : p + 1); }
      tone([520 + vals[i] * 30], 0.05, 'triangle');
      draw(); onChange && onChange(value());
    });
    draw();
    return {
      el: box,
      value,
      set(num) { vals = String(Math.max(0, num)).padStart(rods, '0').slice(-rods).split('').map(Number); draw(); },
      clear() { this.set(0); onChange && onChange(0); },
      hl(rod) { svg.querySelectorAll('.rodhl').forEach(r => r.classList.toggle('on', rod !== null && +r.dataset.hl === rods - 1 - rod)); },
      showReadout(on) { if (ro) ro.style.visibility = on ? 'visible' : 'hidden'; },
    };
  }

  /* ================= képernyő-keret ================= */
  let screen = 0; // minden új képernyő új azonosítót kap: a félbehagyott folyamatok így leállnak
  const alive = (id) => id === screen;
  let lastSay = '';
  function frame(title, back, sayText) {
    Voice.stop();
    screen++;
    lastSay = sayText || '';
    app.innerHTML = '';
    const bar = h(`<header class="bar">
      ${back ? `<button class="ibtn" id="back" aria-label="Vissza">${back === '#/' ? '🏠' : '⬅️'}</button>` : `<a class="ibtn" href="../" aria-label="Kezdőlap (útválasztó)" style="text-decoration:none">🏡</a>`}
      <h1>${esc(title)}</h1>
      <button class="ibtn" id="spk" aria-label="Felolvasás">🔊</button></header>`);
    app.appendChild(bar);
    if (back) $('#back', bar).onclick = () => { location.hash = back; };
    $('#spk', bar).onclick = () => speak(lastSay);
    const main = h('<main class="wrap"></main>');
    app.appendChild(main);
    window.scrollTo(0, 0);
    return main;
  }
  function speak(text) {
    lastSay = text || lastSay;
    const b = $('#spk'); if (b) b.classList.add('speaking');
    return Voice.say(lastSay);
  }
  const autoSay = (text) => { lastSay = text; if (S.set.auto && started) return speak(text); return Promise.resolve(); };
  function burst() {
    const b = h('<div class="burst"></div>');
    for (let i = 0; i < 28; i++) { const s = document.createElement('span'); s.textContent = ['⭐', '🎉', '✨', '💎'][i % 4]; s.style.left = Math.random() * 100 + 'vw'; s.style.animationDelay = Math.random() * 0.8 + 's'; b.appendChild(s); }
    document.body.appendChild(b); setTimeout(() => b.remove(), 3500);
  }

  /* ================= lépések ================= */
  const isSet = (L) => L.cls.k === 'set';
  function stepsOf(L) {
    if (L.kind === 'gála') return ['nezd', 'gyakorolj', 'oklevel'];
    if (L.kind === 'felm') return ['nezd', 'gyakorolj', 'villano', 'proba'];
    if (L.photo) return ['nezd', 'velem', 'gyakorolj', 'proba'];
    return ['nezd', 'velem', 'gyakorolj', 'villano', 'proba'];
  }
  const STEP = {
    nezd: (L) => ({ ico: '👀', t: L.kind === 'felm' || L.kind === 'gála' ? 'Mi lesz ma?' : 'Nézd meg!', d: 'Megmutatom, hogyan kell.' }),
    velem: (L) => ({ ico: '🤝', t: 'Csináld velem!', d: L.pair ? 'Keressük meg a barátokat!' : 'Együtt csináljuk, lépésről lépésre.' }),
    gyakorolj: (L) => ({ ico: '💪', t: L.kind === 'gála' ? 'Bemutató' : 'Gyakorolj!', d: L.kind === 'gála' ? 'Mutasd meg a családnak, mit tudsz!' : 'Minden nap egy kicsit.' }),
    villano: (L) => isSet(L) ? { ico: '📸', t: 'Gyöngyfotó!', d: 'Jól nézd meg, aztán rakd ki!' } : { ico: '⚡', t: 'Villanó számok!', d: 'Gyorsan jönnek a számok, figyelj!' },
    proba: (L) => ({ ico: '🏆', t: L.kind === 'felm' ? 'Felmérő' : 'Próba', d: 'Ha tízből kilenc sikerül, jöhet a következő hét!' }),
    oklevel: () => ({ ico: '🎓', t: 'Oklevél', d: 'Megérdemelted!' }),
  };
  const PRACTICE_DAYS = 2;
  function stepDone(L, k) {
    const s = st(L.n);
    return { nezd: s.demo, velem: s.guided, gyakorolj: s.days.length > 0, villano: s.flash, proba: s.passed, oklevel: s.passed }[k];
  }
  function stepLocked(L, k) {
    if (!unlocked(L.n)) return 'Ez a hét még zárva van.';
    if (k === 'proba' && S.set.strict && st(L.n).days.length < PRACTICE_DAYS && !st(L.n).passed) {
      const left = PRACTICE_DAYS - st(L.n).days.length;
      return `A próba előtt még ${left} napon gyakorolj!`;
    }
    return '';
  }
  function nextStep(L) {
    const ks = stepsOf(L);
    for (const k of ks) if (!stepDone(L, k) && !stepLocked(L, k)) return k;
    if (!st(L.n).passed) return 'gyakorolj'; // várjuk a következő napot: addig gyakorlás
    return null;
  }

  /* ================= kezdőlap ================= */
  function vHome() {
    const cur = currentWeek(), L = LESSONS[cur - 1];
    const allDone = passedCount() === 36;
    const greet = allDone ? 'Szia! Az egész évet befejezted. Gratulálok! Itt bármelyik hetet újra játszhatod.'
      : `Szia! Most ${az(cur)}. hét jön: ${L.t}. Nyomd meg a nagy lila gombot!`;
    const m = frame('Gyöngyszem', null, greet);
    m.appendChild(h(`<div class="hero">
      <div class="title">💎 Gyöngyszem</div>
      <button class="continue pulse" id="cont"><span class="wk">${cur}</span><span><span class="small" style="opacity:.85">${cur}. hét</span><b>${esc(L.t)}</b></span><span class="go">▶</span></button>
      <div class="row"><button class="btn sun" id="play"><span class="ico">🎈</span> Szabad játék</button><button class="btn ghost" id="par"><span class="ico">👪</span> Szülőknek</button></div>
    </div>`));
    $('#cont', m).onclick = () => { location.hash = '#/het/' + cur; };
    $('#play', m).onclick = () => { location.hash = '#/jatek'; };
    $('#par', m).onclick = () => { location.hash = '#/szulo'; };
    for (const T of TERMS) {
      const sec = h(`<section class="term" style="--c:var(--${T.c})"><h2><i></i>${esc(T.t)}</h2><div class="weeks"></div></section>`);
      const w = $('.weeks', sec);
      for (let n = T.from; n <= T.to; n++) {
        const s = st(n), lock = !unlocked(n);
        const b = h(`<button class="wkb ${s.passed ? 'done' : ''} ${n === cur && !allDone ? 'cur' : ''} ${lock ? 'lock' : ''}" aria-label="${n}. hét: ${esc(LESSONS[n - 1].t)}">${lock ? '🔒' : n}${s.passed ? '<span class="tag">⭐</span>' : ''}</button>`);
        b.onclick = () => {
          if (lock) { speak(`Ez ${az(n)}. hét. Még zárva van. Előbb fejezd be ${az(cur)}. hetet!`); return; }
          location.hash = '#/het/' + n;
        };
        w.appendChild(b);
      }
      m.appendChild(sec);
    }
    m.appendChild(h('<p class="small muted center" style="margin-top:22px">A haladás ezen az eszközön, ebben a böngészőben tárolódik.</p>'));
    autoSay(greet);
  }

  /* ================= óra-központ ================= */
  function vLesson(n) {
    const L = LESSONS[n - 1];
    if (!unlocked(n)) { location.hash = '#/'; return; }
    const nx = nextStep(L);
    const s = st(n);
    const nextName = nx ? STEP[nx](L).t : '';
    const intro = `${n}. hét: ${L.t}. ` + (s.passed ? 'Ezt a hetet már teljesítetted! Bármelyik lépést újra játszhatod.'
      : nx ? `Most ez jön: ${nextName} Nyomd meg a sárga gombot!` : '');
    const m = frame(`${n}. hét`, '#/', intro);
    m.appendChild(h(`<div class="hero" style="padding-bottom:4px"><div class="title" style="font-size:clamp(1.6rem,5vw,2.3rem)">${esc(L.t)}</div></div>`));
    const list = h('<div class="steps"></div>');
    for (const k of stepsOf(L)) {
      const meta = STEP[k](L), done = stepDone(L, k), lock = stepLocked(L, k);
      const dots = k === 'gyakorolj' && L.kind !== 'gála' ? `<span class="dots" aria-label="Gyakorlási napok">${[0, 1, 2, 3, 4].map(i => `<i class="${i < s.days.length ? 'on' : ''}"></i>`).join('')}</span>` : '';
      const b = h(`<button class="step ${k === nx ? 'next' : ''} ${done ? 'done' : ''} ${lock ? 'lock' : ''}">
        <span class="si">${meta.ico}</span><span><b>${meta.t}</b><span class="muted small">${esc(lock || meta.d)}</span>${dots}</span>
        <span class="st">${done ? '✅' : lock ? '🔒' : k === nx ? '👉' : ''}</span></button>`);
      b.onclick = () => {
        if (lock) { speak(lock); return; }
        location.hash = `#/het/${n}/${k}`;
      };
      list.appendChild(b);
    }
    m.appendChild(list);
    if (s.days.length && !s.passed && stepLocked(L, 'proba')) {
      m.appendChild(h(`<p class="center muted" style="margin-top:12px">${s.days.includes(today()) ? '🌙 Mára elég ennyi! Holnap folytatjuk.' : '☀️ Ma is gyakorolj egy kicsit!'}</p>`));
    }
    const parent = h(`<details class="parent" style="margin-top:18px"><summary>👪 Szülőknek: mi a cél ezen a héten?</summary>
      <p><b>Cél:</b> ${esc(L.goal)}</p>
      <p style="margin-top:6px"><b>Így segíts (Mondd / Csináld / Figyeld):</b></p><ol>${L.steps.map(x => `<li>${esc(x)}</li>`).join('')}</ol>
      <p><b>Lépcső:</b> ${esc(STAGES[L.st].t)} – ${esc(STAGES[L.st].d)}</p>
      <p style="margin-top:6px"><b>Továbblépés feltétele:</b> ${esc(L.crit)} Az alkalmazás a pontosságot méri (a próbán legalább 9 helyes a 10-ből).</p>
      ${PARENT[L.lv] ? `<p style="margin-top:6px"><b>Üzenet:</b> ${esc(PARENT[L.lv])}</p>` : ''}</details>`);
    m.appendChild(parent);
    autoSay(intro);
  }

  /* ================= „Nézd meg!” – bemutató ================= */
  function demoScript(L) {
    const S1 = [{ say: L.kid, value: 0 }];
    if (L.kind === 'felm') return [...S1, { say: 'Lesz gyakorlás, villanó számok, és a végén a felmérő. Ha tízből kilencet eltalálsz, jöhet a következő rész!', value: 0 }];
    if (L.kind === 'gála') return [...S1, { say: 'Először mutasd meg a családnak a kedvenc feladataidat. Utána jön az oklevél!', value: 0 }];
    if (L.pair) {
      const out = [...S1];
      for (let a = 1; a <= L.pair / 2; a++) out.push({ say: `${GY.WORD[a]} és ${GY.WORD[L.pair - a]}: együtt ${GY.WORD[L.pair]}!`, pair: [a, L.pair] });
      out.push({ say: 'Most te keresed a barátokat!', pair: [0, L.pair] });
      return out;
    }
    if (isSet(L)) {
      const out = [...S1];
      if (L.photo) {
        const v = L.exv[0];
        out.push({ say: 'Jól nézd meg ezt a képet!', value: v });
        out.push({ say: 'Most eltakarom. Emlékszel, mit láttál? Rakd ki a fejedben!', value: v, cover: true });
        out.push({ say: `Ez volt az: ${v}. Most te jössz!`, value: v });
        return out;
      }
      for (const v of L.exv) {
        const d = String(v).split('').map(Number);
        const how = d.length === 2 ? `A tizes rúdon ${GY.describeDigit(d[0])}. Az egyes rúdon ${GY.describeDigit(d[1])}.` : cap(`${GY.describeDigit(v)}.`);
        out.push({ say: `Így néz ki ${az(v)}: ${how}`, value: v, hl: d.length === 2 ? null : 0 });
      }
      out.push({ say: 'Most te jössz! Rakd ki te is!', value: L.exv[L.exv.length - 1] });
      return out;
    }
    const out = [...S1];
    let tot = L.exv[0];
    out.push({ say: `Rakd ki: ${tot}.`, value: tot });
    for (const t of L.exv.slice(1)) {
      const ex = GY.explainTerm(tot, t);
      out.push({ say: GY.termSay(t), value: tot, line: t });
      for (const r of ex.rods) {
        const where = ex.rods.length > 1 || r.rod > 0 ? `${r.rod === 1 ? 'A tizes rúdon' : 'Az egyes rúdon'}: ` : '';
        if (r.type !== 'direct') out.push({ say: `${where}Nincs elég gyöngy, váltunk! ${cap(r.say)}.`, value: tot, hl: r.rod, rule: r.type });
        else if (where) out.push({ say: `${where}${r.say}.`, value: tot, hl: r.rod });
        let prev = tot;
        for (const mv of r.moves) { out.push({ say: cap(mv.say) + '.', value: mv.value, hl: mv.rod, from: prev }); prev = mv.value; }
        tot = r.moves[r.moves.length - 1].value;
      }
    }
    out.push({ say: `Kész! Az eredmény: ${tot}. Most te jössz!`, value: tot, hl: null });
    return out;
  }

  function vDemo(L) {
    const script = demoScript(L);
    const m = frame(`${L.n}. hét · Nézd meg!`, `#/het/${L.n}`, script[0].say);
    const box = h(`<div class="demo">
      <div class="caption" id="cap"></div>
      <div class="sbbox" style="position:relative"></div>
      <div class="row"><button class="btn ghost" id="again"><span class="ico">↺</span> Elölről</button><button class="btn big pulse" id="next"><span class="ico">▶</span> Tovább</button></div>
      <p class="muted small" id="cnt"></p></div>`);
    m.appendChild(box);
    const holder = $('.sbbox', box);
    const usesPairs = !!L.pair;
    const sb = usesPairs ? null : Soroban(holder, GY.rodsFor(L), { interactive: false });
    const pairBox = usesPairs ? h('<div class="pairs" style="margin:0 auto"></div>') : null;
    if (pairBox) holder.appendChild(pairBox);
    let cover = null, i = 0, myId = screen;
    const show = () => {
      const s = script[i];
      $('#cap', box).textContent = s.say;
      $('#cnt', box).textContent = `${i + 1} / ${script.length}`;
      if (sb) {
        sb.set(s.value ?? 0); sb.hl(s.hl ?? null);
        if (s.cover && !cover) { cover = h('<div class="cover"><div><div class="big">🙈</div>Emlékszel?</div></div>'); holder.appendChild(cover); }
        if (!s.cover && cover) { cover.remove(); cover = null; }
      }
      if (pairBox && s.pair) {
        const [a, sum] = s.pair;
        pairBox.innerHTML = Array.from({ length: sum }, (_, k) => `<i class="${k < a ? '' : 'b'}"></i>`).join('');
      }
      $('#next', box).innerHTML = i === script.length - 1 ? '<span class="ico">✅</span> Értem!' : '<span class="ico">▶</span> Tovább';
      if (alive(myId)) speak(s.say);
    };
    $('#next', box).onclick = () => {
      if (i < script.length - 1) { i++; show(); return; }
      st(L.n).demo = true; save();
      location.hash = `#/het/${L.n}`;
    };
    $('#again', box).onclick = () => { i = 0; show(); };
    show();
  }

  /* ================= feladatok ================= */
  /**
   * A feladat-futtató. mode: 'guided' (lépésenkénti ellenőrzés és súgó), 'practice' (végeredmény, hiba után megmutatja),
   * 'test' (végeredmény, súgó nélkül), 'flash' (villanó számok / gyöngyfotó).
   */
  async function runTasks(L, { mode, tasks, title, back, onDone, stage = 0 }) {
    const m = frame(title, back, '');
    const myId = screen;
    const rods = GY.rodsFor(L);
    const res = [];
    const prog = h(`<div class="progress" style="padding-top:14px">${tasks.map(() => '<i></i>').join('')}</div>`);
    m.appendChild(prog);
    const wrap = h(`<div class="task"><div class="prompt" id="pr"></div>
      <div class="stack"><div style="position:relative" id="sbh"></div>
        <div class="row"><button class="btn ghost" id="clr" aria-label="Törlés"><span class="ico">🧽</span></button><button class="btn big ok" id="okb"><span class="ico">✔</span> Kész</button></div>
        <div class="fb" id="fb"></div><div id="extra" class="row"></div></div></div>`);
    m.appendChild(wrap);
    const pr = $('#pr', wrap), fb = $('#fb', wrap), extra = $('#extra', wrap), sbh = $('#sbh', wrap), okb = $('#okb', wrap), clr = $('#clr', wrap);
    const sb = Soroban(sbh, rods, { interactive: true, readout: true });
    let cover = null;
    const setCover = (html) => { if (cover) cover.remove(); cover = null; if (html) { cover = h(`<div class="cover"><div>${html}</div></div>`); sbh.appendChild(cover); } };
    let waitResolve = null;
    okb.onclick = () => { if (waitResolve) { const r = waitResolve; waitResolve = null; r(sb.value()); } };
    clr.onclick = () => sb.clear();
    const waitAnswer = () => new Promise(r => { okb.disabled = false; clr.disabled = false; waitResolve = r; });
    const lock = () => { okb.disabled = true; clr.disabled = true; };
    const button = (html, cls = 'ghost') => new Promise(r => { const b = h(`<button class="btn ${cls}">${html}</button>`); b.onclick = () => r(b); extra.appendChild(b); });
    const clearExtra = () => { extra.innerHTML = ''; };

    async function animate(from, term) {
      const ex = GY.explainTerm(from, term);
      sb.set(from); await sleep(400);
      for (const r of ex.rods) {
        sb.hl(r.rod);
        if (r.type !== 'direct' && alive(myId)) { fb.className = 'fb'; fb.textContent = r.say; await speak(r.say); }
        for (const mv of r.moves) { if (!alive(myId)) return; sb.hl(mv.rod); sb.set(mv.value); await sleep(750); }
      }
      sb.hl(null);
    }
    const ruleSay = (tot, t) => {
      const ex = GY.explainTerm(tot, t);
      if (ex.rods.length === 1 && ex.rods[0].rod === 0) return ex.rods[0].type === 'direct' ? '' : `Váltás! ${cap(ex.rods[0].say)}.`;
      return ex.rods.map(r => `${r.rod === 1 ? 'A tizes rúdon' : 'Az egyes rúdon'} ${r.say}.`).join(' ');
    };
    const setHow = (v) => {
      const d = String(v).split('').map(Number);
      return d.length === 2 && rods === 2 ? `A tizes rúdon ${GY.describeDigit(d[0])}. Az egyes rúdon ${GY.describeDigit(d[1])}.` : cap(`${GY.describeDigit(v)}.`);
    };

    for (let ti = 0; ti < tasks.length; ti++) {
      if (!alive(myId)) return;
      const T = tasks[ti];
      prog.children[ti].classList.add('cur');
      sb.set(0); sb.hl(null); sb.showReadout(true); setCover(null); clearExtra(); fb.textContent = ''; fb.className = 'fb'; lock();
      let firstTry = true;

      if (T.kind === 'pair') {
        // barátkereső: „Mennyi a 3 ötös barátja?”
        const q = `Mennyi ${az(T.a)} barátja? Együtt ${T.sum}.`;
        pr.innerHTML = `<div class="pairs">${Array.from({ length: T.sum }, (_, k) => `<i class="${k < T.a ? '' : 'q'}"></i>`).join('')}</div>
          <div class="say-line">${T.a} + ❓ = ${T.sum}</div><div class="muted">Rakd ki a barátját a szorobanon!</div>`;
        speak(q);
        for (; ;) {
          const v = await waitAnswer(); if (!alive(myId)) return; lock();
          if (v === T.answer) { chimeOk(); fb.className = 'fb ok'; fb.textContent = `Ügyes! ${T.a} és ${T.answer}: együtt ${T.sum}!`; await speak(fb.textContent); break; }
          chimeNo(); firstTry = false; fb.className = 'fb no';
          if (mode === 'test') { fb.textContent = `A barátja: ${T.answer}.`; await speak(`Nem egészen. ${Az(T.a)} barátja ${az(T.answer)}.`); break; }
          fb.textContent = 'Számold meg a szaggatott karikákat!'; await speak(`Nem egészen. Számold meg az üres karikákat! Ennyi kell még, hogy együtt ${T.sum} legyen.`);
        }
      } else if (T.kind === 'set') {
        const v = T.answer;
        if (mode === 'flash' || L.photo) {
          // gyöngyfotó: megmutatjuk, eltakarjuk, kirakja
          const sec = (L.flash && L.flash.photo) || 2;
          pr.innerHTML = '<div class="say-line">📸 Jól nézd meg!</div><div id="ph" style="width:min(100%,320px)"></div>';
          const ph = Soroban($('#ph', pr), rods, { interactive: false, readout: false });
          ph.set(v);
          setCover('<div class="big">👀</div>Először nézd!');
          await speak('Jól nézd meg!');
          await sleep(sec * 1000);
          if (!alive(myId)) return;
          $('#ph', pr).innerHTML = '<div class="cover" style="position:relative;min-height:180px"><div><div class="big">🙈</div>Emlékszel?</div></div>';
          setCover(null);
          speak('Most rakd ki, amit láttál!');
          for (; ;) {
            const a = await waitAnswer(); if (!alive(myId)) return; lock();
            if (a === v) { chimeOk(); fb.className = 'fb ok'; fb.textContent = `Ügyes! Ez ${az(v)}.`; await speak(fb.textContent); break; }
            chimeNo(); firstTry = false; fb.className = 'fb no';
            $('#ph', pr).innerHTML = ''; Soroban($('#ph', pr), rods, { interactive: false, readout: true }).set(v);
            if (mode === 'test' || mode === 'flash') { fb.textContent = `Ez volt: ${v}.`; await speak(`Majdnem! Ez volt: ${v}.`); await sleep(800); break; }
            fb.textContent = 'Nézd meg még egyszer, és rakd ki!'; await speak('Nézd meg még egyszer, és rakd ki úgy!');
          }
        } else {
          pr.innerHTML = `<div class="say-line">Rakd ki:</div><div class="col" style="justify-items:center"><span class="q">${v}</span></div>`;
          sb.showReadout(mode !== 'test');
          speak(`Rakd ki: ${v}.`);
          for (; ;) {
            const a = await waitAnswer(); if (!alive(myId)) return; lock();
            if (a === v) { chimeOk(); sb.showReadout(true); fb.className = 'fb ok'; fb.textContent = `Ügyes! Ez ${az(v)}.`; await speak(fb.textContent); break; }
            chimeNo(); firstTry = false; fb.className = 'fb no';
            if (mode === 'test') { sb.showReadout(true); fb.textContent = `Ez ${az(a)}. ${Az(v)} így néz ki:`; await speak(`Nem egészen. Nézd, így néz ki ${az(v)}.`); sb.set(v); await sleep(1500); break; }
            fb.textContent = setHow(v); await speak(`Nem egészen. ${setHow(v)}`);
            if (mode === 'guided') {
              const b = await Promise.race([button('<span class="ico">👀</span> Mutasd meg'), waitAnswer().then(x => ({ answer: x }))]);
              clearExtra(); lock();
              if (b && b.answer !== undefined) { if (b.answer === v) { chimeOk(); fb.className = 'fb ok'; fb.textContent = 'Ügyes!'; await speak('Ügyes!'); break; } continue; }
              sb.set(v); await speak(`Így! Ez ${az(v)}. Most töröld le, és rakd ki te!`); sb.set(0);
            }
          }
        }
      } else if (mode === 'guided') {
        // lépésenként: minden tag után ellenőrzünk, és megmondjuk a szabályt
        const seq = T.seq;
        pr.innerHTML = `<div class="col">${seq.map((x, k) => `<span data-k="${k}">${GY.termText(x, k === 0)}</span>`).join('')}<div class="line"></div><span class="q">?</span></div>`;
        let tot = 0;
        for (let k = 0; k < seq.length; k++) {
          pr.querySelectorAll('[data-k]').forEach(e => { const kk = +e.dataset.k; e.className = kk === k ? 'hl' : kk < k ? 'done' : ''; });
          const target = k === 0 ? seq[0] : tot + seq[k];
          const sayT = k === 0 ? `Rakd ki: ${seq[0]}.` : `${GY.termSay(seq[k])} ${ruleSay(tot, seq[k])}`;
          fb.className = 'fb'; fb.textContent = k === 0 ? '' : ruleSay(tot, seq[k]);
          speak(sayT);
          for (; ;) {
            const a = await waitAnswer(); if (!alive(myId)) return; lock();
            if (a === target) { tone([700, 900], 0.08); break; }
            chimeNo(); firstTry = false; fb.className = 'fb no';
            const how = k === 0 ? setHow(target) : (ruleSay(tot, seq[k]) || GY.termSay(seq[k]));
            fb.textContent = 'Nem egészen. ' + how;
            await speak('Nem egészen. ' + how);
            const b = await Promise.race([button('<span class="ico">👀</span> Mutasd meg'), waitAnswer().then(x => ({ answer: x }))]);
            clearExtra(); lock();
            if (b && b.answer !== undefined) { if (b.answer === target) { tone([700, 900], 0.08); break; } continue; }
            if (k === 0) { sb.set(target); await speak(`Így! Ez ${az(target)}.`); }
            else { await animate(tot, seq[k]); await speak(`Így! Most ${target} van a szorobanon.`); }
            break;
          }
          tot = target;
        }
        pr.querySelector('.q').textContent = tot;
        chimeOk(); fb.className = 'fb ok'; fb.textContent = `Ügyes! Az eredmény: ${tot}.`;
        await speak(fb.textContent);
      } else {
        // gyakorlás / próba / villanó: a gyerek a végén rakja ki az eredményt
        const seq = T.seq;
        const hideSb = mode === 'flash' || stage >= 1;
        const showTerms = mode === 'flash' || stage < 2;
        sb.showReadout(mode !== 'test');
        if (mode === 'flash') {
          pr.innerHTML = '<div class="flash" id="fl"></div><div class="muted">Figyeld a számokat!</div>';
          setCover('<div class="big">⚡</div>Figyelj!');
          await speak('Figyelj! Jönnek a számok.'); await sleep(400);
          const fl = $('#fl', pr), sec = L.flash.sec;
          for (let k = 0; k < seq.length; k++) {
            if (!alive(myId)) return;
            fl.textContent = GY.termText(seq[k], k === 0);
            await Promise.all([sleep(sec * 1000), speak(k === 0 ? String(seq[0]) : GY.termSay(seq[k]))]);
            fl.textContent = ''; await sleep(300);
          }
          fl.textContent = '❓';
        } else if (hideSb) {
          setCover(stage >= 2 ? '<div class="big">😌</div>Csukd be a szemed!' : '<div class="big">🖐️</div>Számolj a levegőben!');
          pr.innerHTML = showTerms ? `<div class="col">${seq.map((x, k) => `<span data-k="${k}" style="visibility:hidden">${GY.termText(x, k === 0)}</span>`).join('')}<div class="line"></div><span class="q">?</span></div>`
            : '<div class="ear">👂</div><div class="say-line">Figyeld a hangomat!</div>';
          await speak(stage >= 2 ? 'Csukd be a szemed, és képzeld el a gyöngyöket. Figyeld a hangomat!' : 'Most a levegőben számolj, az ujjaddal!');
          await sleep(500);
          for (let k = 0; k < seq.length; k++) {
            if (!alive(myId)) return;
            const el = pr.querySelector(`[data-k="${k}"]`);
            if (el) { pr.querySelectorAll('[data-k]').forEach(e => e.classList.remove('hl')); el.style.visibility = 'visible'; el.classList.add('hl'); }
            await speak(k === 0 ? `${seq[0]}.` : GY.termSay(seq[k]));
            await sleep(stage >= 2 ? 1600 : 1300);
          }
          pr.querySelectorAll('[data-k]').forEach(e => e.classList.remove('hl'));
        } else {
          pr.innerHTML = `<div class="col">${seq.map((x, k) => `<span data-k="${k}">${GY.termText(x, k === 0)}</span>`).join('')}<div class="line"></div><span class="q">?</span></div>
            <button class="btn ghost" id="rep"><span class="ico">🔁</span> Mondd újra</button>`;
          const readSeq = async () => {
            for (let k = 0; k < seq.length; k++) {
              if (!alive(myId)) return;
              pr.querySelectorAll('[data-k]').forEach(e => e.classList.toggle('hl', +e.dataset.k === k));
              await speak(k === 0 ? `Rakd ki: ${seq[0]}.` : GY.termSay(seq[k])); await sleep(250);
            }
            pr.querySelectorAll('[data-k]').forEach(e => e.classList.remove('hl'));
            if (alive(myId)) speak('Mennyi lett? Ha kész vagy, nyomd meg a zöld gombot!');
          };
          $('#rep', pr).onclick = readSeq;
          readSeq();
        }
        if (hideSb) {
          setCover(null);
          if (!showTerms) pr.innerHTML += '<button class="btn ghost" id="rep2"><span class="ico">🔁</span> Mondd újra</button>';
          const r2 = $('#rep2', pr);
          if (r2) r2.onclick = async () => { for (let k = 0; k < seq.length; k++) { if (!alive(myId)) return; await speak(k === 0 ? `${seq[0]}.` : GY.termSay(seq[k])); await sleep(900); } };
          speak('Mennyi lett? Rakd ki a szorobanon!');
        }
        const a = await waitAnswer(); if (!alive(myId)) return; lock();
        const q = pr.querySelector('.q'); if (q) q.textContent = T.answer;
        sb.showReadout(true);
        if (a === T.answer) { chimeOk(); fb.className = 'fb ok'; fb.textContent = ['Ügyes!', 'Szuper!', 'Pontos!', 'Nagyon jó!'][ti % 4] + ` Az eredmény: ${T.answer}.`; await speak(fb.textContent); }
        else {
          chimeNo(); firstTry = false; fb.className = 'fb no';
          fb.textContent = `Ez most ${a}. A helyes: ${T.answer}.`;
          await speak(`Nem egészen. Az eredmény: ${T.answer}.`);
          if (mode === 'practice') {
            const b = await Promise.race([button('<span class="ico">👀</span> Mutasd meg'), button('<span class="ico">▶</span> Tovább', 'ok')]);
            const show = b.textContent.includes('Mutasd');
            clearExtra();
            if (show) {
              let tot = seq[0]; sb.set(tot); await speak(`Rakd ki: ${tot}.`);
              for (const t of seq.slice(1)) { if (!alive(myId)) return; fb.className = 'fb'; fb.textContent = GY.termSay(t); await speak(GY.termSay(t)); await animate(tot, t); tot += t; }
              await speak(`Így lesz ${tot}.`);
            }
          } else await sleep(700);
        }
      }
      res.push(firstTry);
      prog.children[ti].classList.remove('cur');
      prog.children[ti].classList.add(firstTry ? 'ok' : 'no');
      if (!alive(myId)) return;
      if (ti < tasks.length - 1) await sleep(500);
    }
    if (alive(myId)) onDone(res.filter(Boolean).length, tasks.length);
  }

  function vResult({ L, title, score, total, passLine, lines, actions }) {
    const ok = score >= passLine;
    const stars = Math.max(1, Math.round(score / total * 5));
    const say = `${ok ? 'Gratulálok!' : 'Szép munka!'} ${total} feladatból ${score} sikerült. ${lines}`;
    const m = frame(title, `#/het/${L.n}`, say);
    m.appendChild(h(`<div class="result"><div class="stars">${'⭐'.repeat(stars)}${'☆'.repeat(5 - stars)}</div>
      <h2>${score} / ${total}</h2><p class="say-line" style="font-size:1.25rem">${esc(lines)}</p><div class="row" id="acts"></div></div>`));
    const acts = $('#acts', m);
    for (const [label, cls, fn] of actions) { const b = h(`<button class="btn ${cls}">${label}</button>`); b.onclick = fn; acts.appendChild(b); }
    if (ok) { burst(); chimeOk(); }
    autoSay(say);
  }

  const seed = () => (Date.now() ^ (Math.random() * 1e9)) >>> 0;
  const backTo = (L) => () => { location.hash = `#/het/${L.n}`; };

  function vGuided(L) {
    const tasks = L.pair ? GY.genSet({ k: 'pair', sum: L.pair }, 4, seed()) : GY.genSet(L.cls, 3, seed());
    runTasks(L, {
      mode: 'guided', tasks, title: `${L.n}. hét · Csináld velem!`, back: `#/het/${L.n}`,
      onDone: (score, total) => {
        st(L.n).guided = true; save();
        vResult({ L, title: 'Csináld velem!', score, total, passLine: 0, lines: 'Együtt ment! Most gyakorolj egyedül is!', actions: [['<span class="ico">💪</span> Gyakorolj!', 'big ok pulse', () => { location.hash = `#/het/${L.n}/gyakorolj`; }], ['<span class="ico">↺</span> Még egyszer', 'ghost', () => vGuided(L)]] });
      },
    });
  }
  function vPractice(L) {
    const tasks = GY.genSet(L.cls, L.kind === 'gála' ? 6 : 8, seed());
    const stage = L.photo ? 0 : Math.min(L.st, 2);
    runTasks(L, {
      mode: 'practice', tasks, stage, title: `${L.n}. hét · ${STEP.gyakorolj(L).t}`, back: `#/het/${L.n}`,
      onDone: (score, total) => {
        const s = st(L.n), d = today();
        if (!s.days.includes(d)) s.days.push(d);
        s.days = s.days.slice(-5);
        if (L.kind === 'gála' && score >= Math.ceil(total * 0.5)) s.passed = true;
        save();
        const nx = nextStep(L);
        const locked = stepLocked(L, 'proba');
        const msg = L.kind === 'gála' ? 'Jöhet az oklevél!' : nx === 'villano' ? 'Most jöhetnek a villanó számok!' : (!s.passed && locked && stepsOf(L).includes('proba')) ? 'Mára ennyi elég! Holnap folytatjuk.' : 'Ügyesen gyakoroltál!';
        const acts = [];
        if (L.kind === 'gála') acts.push(['<span class="ico">🎓</span> Oklevél', 'big sun pulse', () => { location.hash = '#/oklevel'; }]);
        else if (nx && nx !== 'gyakorolj') acts.push([`<span class="ico">${STEP[nx](L).ico}</span> ${STEP[nx](L).t}`, 'big ok pulse', () => { location.hash = `#/het/${L.n}/${nx}`; }]);
        acts.push(['<span class="ico">↺</span> Még egyszer', 'ghost', () => vPractice(L)], ['<span class="ico">🏠</span>', 'ghost', backTo(L)]);
        vResult({ L, title: 'Gyakorlás', score, total, passLine: total, lines: msg, actions: acts });
      },
    });
  }
  function vFlash(L) {
    const tasks = isSet(L) ? GY.genSet(L.cls, 5, seed()) : GY.genSet(GY.flashCfg(L), 3, seed());
    runTasks(L, {
      mode: 'flash', tasks, title: `${L.n}. hét · ${STEP.villano(L).t}`, back: `#/het/${L.n}`,
      onDone: (score, total) => {
        st(L.n).flash = true; save();
        const nx = nextStep(L);
        const acts = [];
        if (nx === 'proba') acts.push(['<span class="ico">🏆</span> Próba', 'big ok pulse', () => { location.hash = `#/het/${L.n}/proba`; }]);
        acts.push(['<span class="ico">↺</span> Még egyszer', 'ghost', () => vFlash(L)], ['<span class="ico">🏠</span>', 'ghost', backTo(L)]);
        vResult({ L, title: STEP.villano(L).t, score, total, passLine: total, lines: score === total ? 'Villámgyors vagy!' : 'A villanó számok gyakorlással egyre könnyebbek.', actions: acts });
      },
    });
  }
  function vTest(L) {
    const lockMsg = stepLocked(L, 'proba');
    if (lockMsg) { location.hash = `#/het/${L.n}`; return; }
    const tasks = L.pair ? GY.genSet({ k: 'pair', sum: L.pair }, 10, seed()) : GY.genSet(L.cls, 10, seed());
    const stage = L.photo ? 0 : Math.min(L.st, 2);
    runTasks(L, {
      mode: 'test', tasks, stage, title: `${L.n}. hét · ${STEP.proba(L).t}`, back: `#/het/${L.n}`,
      onDone: (score, total) => {
        const s = st(L.n);
        s.best = Math.max(s.best ?? 0, score);
        const pass = score >= 9;
        if (pass) s.passed = true;
        save();
        const acts = pass && L.n < 36 ? [[`<span class="ico">▶</span> ${L.n + 1}. hét`, 'big ok pulse', () => { location.hash = `#/het/${L.n + 1}`; }]] : [];
        acts.push(['<span class="ico">💪</span> Gyakorlás', pass ? 'ghost' : 'big ok pulse', () => { location.hash = `#/het/${L.n}/gyakorolj`; }], ['<span class="ico">🏠</span>', 'ghost', () => { location.hash = '#/'; }]);
        vResult({ L, title: STEP.proba(L).t, score, total, passLine: 9,
          lines: pass ? (L.n < 36 ? `Kinyílt ${az(L.n + 1)}. hét!` : 'Kész az egész év!') : 'Még gyakorolunk egy kicsit, és holnap újra próbáljuk. Egy hét lehet két hét is!', actions: acts });
      },
    });
  }

  /* ================= szabad játék ================= */
  function vPlay() {
    const say = 'Szabad játék! Rakj ki bármilyen számot, és én megmondom, mennyi.';
    const m = frame('Szabad játék', '#/', say);
    const box = h('<div class="demo"><div class="sbbox"></div><div class="row"><button class="btn ghost" id="clr"><span class="ico">🧽</span> Törlés</button><button class="btn sun" id="chal"><span class="ico">🎯</span> Adj feladatot!</button></div><div class="fb" id="fb"></div></div>');
    m.appendChild(box);
    let target = null, tmr = null;
    const fb = $('#fb', box);
    const sb = Soroban($('.sbbox', box), 3, {
      onChange: (v) => {
        clearTimeout(tmr);
        tmr = setTimeout(() => {
          if (target !== null && v === target) { chimeOk(); fb.className = 'fb ok'; fb.textContent = `Ügyes! Ez ${az(v)}!`; speak(fb.textContent); target = null; }
          else speak(String(v));
        }, 650);
      },
    });
    $('#clr', box).onclick = () => { sb.clear(); fb.textContent = ''; };
    $('#chal', box).onclick = () => { target = Math.floor(Math.random() * 100); fb.className = 'fb'; fb.textContent = `Rakd ki: ${target}`; speak(`Rakd ki: ${target}.`); };
    autoSay(say);
  }

  /* ================= oklevél ================= */
  function vCert() {
    const n = passedCount();
    const name = S.name || '';
    const say = `Oklevél! ${name ? name + ', ' : ''}${n} hetet teljesítettél a Gyöngyszem-módszerben. Gratulálok!`;
    const m = frame('Oklevél', '#/', say);
    const d = new Date();
    m.appendChild(h(`<div class="stack" style="padding-top:18px">
      <div class="cert"><div style="font-size:3.5rem">🏅</div><h2>Oklevél</h2>
        <div class="name">${esc(name) || '&nbsp;'}</div>
        <p style="font-size:1.25rem">sikeresen teljesített <b>${n}</b> hetet<br>a <b>Gyöngyszem-módszer</b> első tanévéből.</p>
        <p style="font-size:2rem">${'💎'.repeat(Math.min(5, Math.max(1, Math.round(n / 7))))}</p>
        <p class="muted">${d.getFullYear()}. ${['január', 'február', 'március', 'április', 'május', 'június', 'július', 'augusztus', 'szeptember', 'október', 'november', 'december'][d.getMonth()]} ${d.getDate()}.</p></div>
      <div class="row noprint"><label class="small" style="display:flex;gap:8px;align-items:center">Név: <input id="nm" type="text" value="${esc(name)}" style="font:inherit;padding:8px;border-radius:10px;border:2px solid var(--line)"></label><button class="btn sun" id="pr"><span class="ico">🖨️</span> Nyomtatás</button></div>
      <p class="muted center noprint">Nyári terv: hetente 3 × 10 perc szabad játék vagy gyakorlás, hogy ősszel ne kelljen újrakezdeni.</p></div>`));
    $('#nm', m).oninput = (e) => { S.name = e.target.value.slice(0, 40); save(); $('.name', m).textContent = S.name || ' '; };
    $('#pr', m).onclick = () => window.print();
    if (n >= 1) burst();
    autoSay(say);
  }

  /* ================= szülői sarok ================= */
  function vParentGate() {
    const say = 'Ez a szülők sarka. Kérd meg anyát vagy apát!';
    const m = frame('Szülőknek', '#/', say);
    const b = h('<div class="result"><div style="font-size:4rem">👪</div><p class="say-line">Szülői sarok</p><p class="muted">Tartsa lenyomva a gombot 2 másodpercig.</p><button class="btn big hold" id="hold">🔓 Tartsa lenyomva</button></div>');
    m.appendChild(b);
    const btn = $('#hold', b);
    let t0 = 0, raf = 0;
    const stop = () => { cancelAnimationFrame(raf); btn.style.setProperty('--p', '0%'); };
    btn.addEventListener('pointerdown', (e) => {
      e.preventDefault(); t0 = performance.now();
      const tick = () => { const p = (performance.now() - t0) / 2000; btn.style.setProperty('--p', Math.min(100, p * 100) + '%'); if (p >= 1) { parentOpen = true; vParent(); } else raf = requestAnimationFrame(tick); };
      raf = requestAnimationFrame(tick);
    });
    ['pointerup', 'pointerleave', 'pointercancel'].forEach(ev => btn.addEventListener(ev, stop));
    autoSay(say);
  }
  let parentOpen = false;
  function vParent() {
    const m = frame('Szülői sarok', '#/', 'Szülői sarok.');
    const cur = currentWeek(), L = LESSONS[cur - 1];
    const voiceInfo = !Voice.ok ? '<div class="warn">Ez a böngésző nem tud felolvasni. Próbálja Chrome-ban vagy Safariban.</div>'
      : Voice.hu ? `<div class="okbox">Magyar hang: ${esc(Voice.voice.name)}</div>`
        : '<div class="warn">Nem találtunk magyar beszédhangot ezen az eszközön, ezért a felolvasás idegen akcentussal szólhat vagy néma maradhat. Androidon: Beállítások › Szövegfelolvasó › Google-beszédszolgáltatás › magyar hangcsomag. iPhone/iPad: Beállítások › Kisegítő lehetőségek › Felolvasott tartalom › Hangok › Magyar. Windows: Beállítások › Idő és nyelv › Beszéd › Hangok hozzáadása › Magyar.</div>';
    const rows = LESSONS.map(x => { const s = st(x.n); return `<tr><td>${x.n}.</td><td>${esc(x.t)}</td><td>${s.passed ? '✅' : unlocked(x.n) ? (s.days.length ? '▶️' : '•') : '🔒'}</td><td>${s.days.length}</td><td>${s.best ?? '–'}</td></tr>`; }).join('');
    m.appendChild(h(`<div class="stack parentpage" style="padding-top:18px">
      <section class="card"><h2>Hogyan működik?</h2>
        <p>A gyerek hétről hétre halad, a 36 hetes első tanév (0–3. szint) sorrendjében. Minden hét lépései:</p>
        <ol><li><b>Nézd meg!</b> – felolvasott, lépésenként vezetett bemutató a szorobanon.</li>
        <li><b>Csináld velem!</b> – minden lépés után ellenőrzés; hibánál a gép kimondja a szabályt („öt hozzá, egy el”), és meg is mutatja.</li>
        <li><b>Gyakorolj!</b> – 8 feladat; a hét lépcsője szerint kézzel, árnyék-abakusszal vagy csukott szemmel (csak hallás után). Minden gyakorlási nap egy pötty.</li>
        <li><b>Villanó számok</b> vagy <b>Gyöngyfotó</b>.</li>
        <li><b>Próba</b> – 10 feladat súgó nélkül; legalább 9 helyes válasz nyitja a következő hetet.</li></ol>
        <p class="muted small">A feladatokat a gép állítja össze és ellenőrzi: rudanként szimulálja a gyöngyállást, és csak az adott hét szabályait engedi. Golyóváltás a 14. hét előtt sehol nem fordul elő.</p></section>
      <section class="card"><h2>Szülői aranyszabályok</h2><ul>${GOLDEN.map(g => `<li>${esc(g)}</li>`).join('')}</ul>
        <p class="muted small">A valódi szoroban használata erősen ajánlott: az app a képernyőn mutatja, de a kézi mozdulat a lényeg.</p></section>
      <section class="card"><h2>A mostani hét: ${cur}. ${esc(L.t)}</h2>
        <p><b>Cél:</b> ${esc(L.goal)}</p><ol>${L.steps.map(x => `<li>${esc(x)}</li>`).join('')}</ol>
        <p><b>Továbblépés:</b> ${esc(L.crit)}</p>${PARENT[L.lv] ? `<p><b>Üzenet:</b> ${esc(PARENT[L.lv])}</p>` : ''}</section>
      <section class="card"><h2>Felolvasás</h2>${voiceInfo}
        <label><input type="checkbox" id="auto" ${S.set.auto ? 'checked' : ''}> Új képernyőn automatikus felolvasás</label>
        <label>Tempó <input type="range" id="rate" min="0.6" max="1.2" step="0.05" value="${S.set.rate}"> <span id="rv">${String(S.set.rate).replace('.', ',')}</span></label>
        <button class="btn ghost" id="test">🔊 Próba-felolvasás</button></section>
      <section class="card"><h2>Haladás</h2>
        <label><input type="checkbox" id="strict" ${S.set.strict ? 'checked' : ''}> A próba csak ${PRACTICE_DAYS} külön napon végzett gyakorlás után nyílik (ajánlott: lassú, elmélyítő tempó)</label>
        <label><input type="checkbox" id="all" ${S.unlockAll ? 'checked' : ''}> Minden hét legyen nyitva (pl. ha már járt szorobanórára)</label>
        <div style="overflow-x:auto"><table><tr><th>Hét</th><th>Téma</th><th>Állapot</th><th>Gyak. nap</th><th>Legjobb próba</th></tr>${rows}</table></div>
        <div class="row" style="justify-content:flex-start;margin-top:12px">
          <button class="btn ghost" id="exp">💾 Mentés fájlba</button>
          <label class="btn ghost" style="margin:0">📂 Visszaállítás<input type="file" id="imp" accept="application/json" hidden></label>
          <button class="btn coral" id="reset">🗑️ Haladás törlése</button></div>
        <p class="muted small">A haladás csak ezen az eszközön, ebben a böngészőben tárolódik; a böngészési adatok törlése a haladást is törli. Szerverre semmi nem kerül.</p></section>
    </div>`));
    $('#auto', m).onchange = (e) => { S.set.auto = e.target.checked; save(); };
    $('#rate', m).oninput = (e) => { S.set.rate = +e.target.value; $('#rv', m).textContent = String(S.set.rate).replace('.', ','); save(); };
    $('#test', m).onclick = () => speak('Szia! Én olvasom fel a feladatokat. Négy hozzá: öt hozzá, egy el.');
    $('#strict', m).onchange = (e) => { S.set.strict = e.target.checked; save(); };
    $('#all', m).onchange = (e) => { S.unlockAll = e.target.checked; save(); };
    $('#exp', m).onclick = () => {
      const a = document.createElement('a');
      a.href = URL.createObjectURL(new Blob([JSON.stringify(S, null, 1)], { type: 'application/json' }));
      a.download = `gyongyszem-mentes-${today()}.json`; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 2000);
    };
    $('#imp', m).onchange = async (e) => {
      const f = e.target.files[0]; if (!f) return;
      try {
        const d = JSON.parse(await f.text());
        if (!d || typeof d.p !== 'object') throw new Error();
        S = Object.assign(structuredClone(DEF), d); S.set = Object.assign({}, DEF.set, d.set); save(); alert('Visszaállítva.'); vParent();
      } catch { alert('Ez nem Gyöngyszem-mentés.'); }
    };
    $('#reset', m).onclick = () => { if (confirm('Biztosan törli a teljes haladást? Ez nem vonható vissza.')) { S.p = {}; save(); vParent(); } };
  }

  /* ================= útválasztás ================= */
  let started = false;
  function route() {
    const parts = (location.hash || '#/').replace(/^#\/?/, '').split('/').filter(Boolean);
    if (parts[0] === 'het' && parts[1]) {
      const n = Math.min(36, Math.max(1, parseInt(parts[1], 10) || 1)), L = LESSONS[n - 1];
      if (!unlocked(n)) { location.hash = '#/'; return; }
      const k = parts[2];
      if (!k) return vLesson(n);
      if (!stepsOf(L).includes(k)) { location.hash = `#/het/${n}`; return; }
      if (k === 'nezd') return vDemo(L);
      if (k === 'velem') return vGuided(L);
      if (k === 'gyakorolj') return vPractice(L);
      if (k === 'villano') return vFlash(L);
      if (k === 'proba') return vTest(L);
      if (k === 'oklevel') { location.hash = '#/oklevel'; return; }
    }
    if (parts[0] === 'jatek') return vPlay();
    if (parts[0] === 'oklevel') return vCert();
    if (parts[0] === 'szulo') return parentOpen ? vParent() : vParentGate();
    return vHome();
  }
  window.addEventListener('hashchange', route);

  // Az első koppintás kell a hanghoz (iOS/Chrome csak felhasználói művelet után enged felolvasást).
  const gate = h('<div class="start"><div style="display:grid;justify-items:center"><button aria-label="Indulás">▶</button><p>💎 Gyöngyszem</p></div></div>');
  document.body.appendChild(gate);
  $('button', gate).onclick = () => {
    started = true; gate.remove();
    try { actx ||= new (window.AudioContext || window.webkitAudioContext)(); actx.resume(); } catch { }
    if (Voice.ok) { try { speechSynthesis.cancel(); speechSynthesis.speak(new SpeechSynthesisUtterance(' ')); } catch { } }
    if (S.set.auto && lastSay) speak(lastSay);
  };
  route();

  if ('serviceWorker' in navigator && location.protocol === 'https:') {
    window.addEventListener('load', () => navigator.serviceWorker.register('sw.js').catch(() => { }));
  }
})();
