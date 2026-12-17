#!/usr/bin/env node
// HIPPI Chrome (kullanıcının bir kez giriş yaptığı kalıcı profil) üzerinde iş yapar. Port 9333.
// Kullanım: node hippi-tarayici.mjs liste | ac <url> | metin [sekme] | js <ifade> [sekme] | ekran <dosya.png> [sekme] | kapat <sekme>
const P = process.env.HIPPI_CDP || 'http://127.0.0.1:9333';
const [cmd, a1, a2] = process.argv.slice(2);
const j = async (p, o) => (await fetch(P + p, o)).json();
async function sekme(id) { const l = (await j('/json/list')).filter(t => t.type === 'page'); return id ? l.find(t => t.id.startsWith(id)) : l[0]; }
function baglan(ws) { return new Promise((ok, no) => { const s = new WebSocket(ws); let n = 0; const bek = {};
  s.onopen = () => ok({ gonder: (method, params = {}) => new Promise(r => { const id = ++n; bek[id] = r; s.send(JSON.stringify({ id, method, params })); }), kapat: () => s.close() });
  s.onmessage = e => { const m = JSON.parse(e.data); if (m.id && bek[m.id]) bek[m.id](m.result || m); }; s.onerror = no; }); }
async function calistir(t, ifade) { const c = await baglan(t.webSocketDebuggerUrl); const r = await c.gonder('Runtime.evaluate', { expression: ifade, awaitPromise: true, returnByValue: true }); c.kapat(); return r.result ? r.result.value : r; }
try {
  if (cmd === 'liste') for (const t of (await j('/json/list')).filter(t => t.type === 'page')) console.log(t.id.slice(0, 8), t.url.slice(0, 90), '|', t.title.slice(0, 50));
  else if (cmd === 'ac') { const t = await j('/json/new?' + encodeURI(a1), { method: 'PUT' }); console.log('açıldı', t.id.slice(0, 8), a1); }
  else if (cmd === 'metin') { const t = await sekme(a1); await new Promise(r => setTimeout(r, 1500)); console.log(String(await calistir(t, 'document.body.innerText')).slice(0, 20000)); }
  else if (cmd === 'js') { const t = await sekme(a2); console.log(JSON.stringify(await calistir(t, a1), null, 1)); }
  else if (cmd === 'ekran') { const t = await sekme(a2); const c = await baglan(t.webSocketDebuggerUrl); const r = await c.gonder('Page.captureScreenshot', { format: 'png' }); c.kapat();
    (await import('fs')).writeFileSync(a1, Buffer.from(r.data, 'base64')); console.log('kaydedildi', a1); }
  else if (cmd === 'kapat') { const t = await sekme(a1); await fetch(P + '/json/close/' + t.id); console.log('kapandı'); }
  else console.log('komutlar: liste | ac <url> | metin [sekme] | js <ifade> [sekme] | ekran <dosya> [sekme] | kapat <sekme>');
} catch (e) { console.log('HIPPI Chrome kapalı ya da ulaşılamıyor (' + P + '). Önce: bash ~/hippi/hesap-ac.sh --hazirla', e.message); process.exit(1); }
