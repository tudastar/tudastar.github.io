@file:OptIn(ExperimentalWasmJsInterop::class)

package com.example.tudastar.platform

import kotlin.js.Promise

/*
 * A böngésző API-jai (localStorage, fetch, hang, beszéd, megosztás, fájlok) kis JavaScript-hidakon át.
 * Minden híd hibatűrő: ha egy API nem érhető el (pl. privát ablak), az app akkor is fut tovább.
 */

// ---------- localStorage ----------

internal fun lsGet(key: String): String? =
    js("(() => { try { return window.localStorage.getItem(key); } catch (e) { return null; } })()")

internal fun lsSet(key: String, value: String): Boolean =
    js("(() => { try { window.localStorage.setItem(key, value); return true; } catch (e) { console.warn('localStorage', e); return false; } })()")

internal fun lsRemove(key: String): Unit =
    js("{ try { window.localStorage.removeItem(key); } catch (e) {} }")

/** Kéri a böngészőt, hogy a tárolt adatokat ne törölje automatikusan helyhiány esetén. */
internal fun requestPersistentStorage(): Unit =
    js("{ try { if (navigator.storage && navigator.storage.persist) navigator.storage.persist(); } catch (e) {} }")

// ---------- fetch ----------

internal fun fetchText(url: String): Promise<JsString> =
    js("fetch(url).then(r => { if (!r.ok) throw new Error('HTTP ' + r.status + ': ' + url); return r.text(); })")

// ---------- hang ----------

internal fun preloadSound(url: String): Unit =
    js("{ try { (window.__tudastarSounds = window.__tudastarSounds || {})[url] = new Audio(url); window.__tudastarSounds[url].preload = 'auto'; } catch (e) {} }")

internal fun playSound(url: String, volume: Double): Unit =
    js("{ try { const base = (window.__tudastarSounds || {})[url]; const a = base ? base.cloneNode() : new Audio(url); a.volume = volume; const p = a.play(); if (p) p.catch(() => {}); } catch (e) {} }")

// ---------- beszéd (Web Speech API) ----------

internal fun ttsSupported(): Boolean =
    js("typeof window.speechSynthesis !== 'undefined' && typeof window.SpeechSynthesisUtterance !== 'undefined'")

internal fun ttsCancel(): Unit =
    js("{ try { window.speechSynthesis.cancel(); } catch (e) {} }")

internal fun ttsSpeak(text: String, rate: Double, index: Int, onStart: (Int) -> Unit, onEnd: (Int) -> Unit, onError: (Int) -> Unit): Unit =
    js("""{
        try {
            const u = new SpeechSynthesisUtterance(text);
            u.lang = 'hu-HU';
            u.rate = rate;
            const voices = window.speechSynthesis.getVoices() || [];
            const hu = voices.find(v => v.lang && v.lang.toLowerCase().startsWith('hu'));
            if (hu) u.voice = hu;
            u.onstart = () => onStart(index);
            u.onend = () => onEnd(index);
            u.onerror = () => onError(index);
            window.speechSynthesis.speak(u);
        } catch (e) { onError(index); }
    }""")

// ---------- üzenet, megosztás, fájlok ----------

internal fun showToast(text: String, millis: Int): Unit =
    js("""{
        const t = document.getElementById('toast');
        if (t) {
            t.textContent = text;
            t.classList.add('show');
            clearTimeout(window.__toastTimer);
            window.__toastTimer = setTimeout(() => t.classList.remove('show'), millis);
        }
    }""")

/** Web Share API, ha van; különben vágólap. Igazat ad, ha a vágólapra másolt. */
internal fun shareTextJs(title: String, text: String, onCopied: () -> Unit): Unit =
    js("""{
        if (navigator.share) {
            navigator.share({ title: title, text: text }).catch(() => {});
        } else if (navigator.clipboard) {
            navigator.clipboard.writeText(text).then(() => onCopied()).catch(() => {});
        }
    }""")

internal fun downloadText(fileName: String, mimeType: String, content: String): Boolean =
    js("""(() => {
        try {
            const blob = new Blob([content], { type: mimeType });
            const url = URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url; a.download = fileName;
            document.body.appendChild(a); a.click(); a.remove();
            setTimeout(() => URL.revokeObjectURL(url), 5000);
            return true;
        } catch (e) { return false; }
    })()""")

internal fun pickTextFile(onText: (String) -> Unit, onError: (String) -> Unit): Unit =
    js("""{
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = '.json,application/json';
        input.onchange = () => {
            const f = input.files && input.files[0];
            if (f) f.text().then(t => onText(t)).catch(e => onError(String(e)));
        };
        input.click();
    }""")

/** PNG megosztása (mobilon Web Share fájllal), különben letöltés. */
internal fun shareOrDownloadPng(dataUrl: String, fileName: String, title: String): Unit =
    js("""{
        fetch(dataUrl).then(r => r.blob()).then(blob => {
            const file = new File([blob], fileName, { type: 'image/png' });
            if (navigator.canShare && navigator.canShare({ files: [file] })) {
                navigator.share({ files: [file], title: title }).catch(() => {});
            } else {
                const url = URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = url; a.download = fileName;
                document.body.appendChild(a); a.click(); a.remove();
                setTimeout(() => URL.revokeObjectURL(url), 5000);
            }
        });
    }""")

// ---------- egyéb ----------

internal fun randomBytesBase64(n: Int): String =
    js("btoa(String.fromCharCode.apply(null, crypto.getRandomValues(new Uint8Array(n))))")

internal fun nfdFirstChar(s: String): String =
    js("s.normalize('NFD').charAt(0)")

internal fun isPageVisible(): Boolean =
    js("document.visibilityState === 'visible'")

internal fun onPageHidden(callback: () -> Unit): Unit =
    js("{ document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'hidden') callback(); }); window.addEventListener('pagehide', () => callback()); }")

/** A betöltő képernyő eltüntetése, amikor az app kirajzolódott. */
internal fun hideLoader(): Unit =
    js("{ const l = document.getElementById('loader'); if (l) { l.classList.add('hidden'); setTimeout(() => l.remove(), 600); } }")
