// app-campo-stagioni-30-12: la scena della stagione nel campo, provata nella pagina vera col relay finto (pagina-finta.mjs). Conta i disegni avvolgendo `clearRect`:
// a riposo devono essere zero, col mouse, la scrittura e l'invio devono esserci e poi finire. Guarda anche la forma (intera, bordo dove manca il posto), il
// contrasto di quello che si legge sopra la scena, il tasto della stagione, i punti della tela con due dita, l'interruttore, il movimento ridotto e quando si scarica il codice.
//   node scripts/campo-stagioni.mjs <cartella della build>       exit 1 se una regola non vale; dura circa cinque minuti
process.env.CHROME_FLAGS ??= '--use-angle=swiftshader --enable-unsafe-swiftshader --disable-features=BackForwardCache' // l'acqua la disegna WebGL; le pagine lasciate non tengono aperto il loro flusso
const { base, close, ev, fresh, relay, send, sleep } = await import('./pagina-finta.mjs')

const N = 'storefront', STAGIONI = ['inverno', 'primavera', 'estate', 'autunno']
let rotte = 0
const dice = (ok, cosa, valore = '') => { if (!ok) rotte++; console.log(`${ok ? '  ok ' : 'ROTTO'} ${cosa}${valore === '' ? '' : `: ${valore}`}`) }

// Una demo nuova per ogni caso: la sessione ferma e senza messaggi, oppure al lavoro con la sua conversazione.
function vuota(si) {
  fresh((p, n) => { if (si && n === N && p.entries) p.entries.length = 0 })
  const s = relay.demo.state.sessions.find(x => x.name === N); relay.demo.state.approvals = []
  Object.assign(s, { question: null, needs: null, needs_you: null }, si ? { outcome: null, state: 'idle', next: null, steps: null, resolved: null } : {})
}

const schermo = (width, height, deviceScaleFactor, mobile = false) => send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor, mobile })
const ridotto = si => send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-reduced-motion', value: si ? 'reduce' : 'no-preference' }] })
await send('Page.addScriptToEvaluateOnNewDocument', { source: `window.__d = 0; { const c = CanvasRenderingContext2D.prototype.clearRect; CanvasRenderingContext2D.prototype.clearRect = function (...a) { if (this.canvas.classList.contains('stagione')) window.__d++; return c.apply(this, a) } }` })
const TELA = `document.querySelector('form.field > canvas.stagione')`
async function apri(stagione, tema = 'night', altro = '', chi = N) {
  // Vuoto anche il browser: ricorda i messaggi appena mandati e le chat viste, e la chat non sarebbe più vuota.
  await ev(`localStorage.clear(); sessionStorage.clear(); 1`); await send('Storage.clearDataForOrigin', { origin: base, storageTypes: 'indexeddb,cache_storage' })
  await send('Page.navigate', { url: `${base}/version.json` }); await ev(`localStorage.clear(); localStorage.setItem('cm.primaSeen', '1'); localStorage.setItem('cm.stagione', '${stagione}'); localStorage.setItem('cm.theme', '${tema}'); ${altro}; 1`)
  await send('Page.navigate', { url: `${base}/?s=${chi}&panel=1&wide=1&t=x` })
  for (let i = 0; i < 40 && !(await ev(`!!${TELA}`)); i++) await sleep(150)
  await sleep(1200)
  if (await ev(`!!document.querySelector('form.field')?.closest('[inert]') || !document.querySelector('form.field')`)) dice(false, 'la chat è davanti')
}
const conta = async ms => { const a = await ev('__d'); await sleep(ms); return (await ev('__d')) - a }
const forma = () => ev(`${TELA}?.dataset.forma ?? 'niente'`)
const campo = async () => JSON.parse(await ev(`JSON.stringify((r => ({ x: r.x, y: r.y, w: r.width, h: r.height }))(document.querySelector('form.field').getBoundingClientRect()))`))
const topo = (x, y) => send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
const striscia = async c => { for (let i = 0; i < 14; i++) { await topo(c.x + c.w * (.2 + i * .04), c.y - 12 + (i % 3) * 5); await sleep(24) } }
const fermo = async () => { for (let i = 0; i < 90; i++) if (await conta(400) === 0) return (i + 1) * 400; return 0 }

// Il contrasto peggiore dietro una scritta: i punti della tela sopra il fondo della pagina, sotto ogni segno del campo.
const CONTRASTO = `JSON.stringify((() => {
  const t = ${TELA}, f = t.closest('form'), g = t.getContext('2d'), T = t.getBoundingClientRect(), k = t.width / T.width
  const num = v => v.match(/[\\d.]+/g).map(Number), lum = c => { const [r, g, b] = c.map(v => (v /= 255) <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4); return .2126 * r + .7152 * g + .0722 * b }
  let fondo = [0, 0, 0]; for (let e = f; e; e = e.parentElement) { const b = num(getComputedStyle(e).backgroundColor); if (b.length === 3 || b[3] === 1) { fondo = b.slice(0, 3); break } }
  const a = f.querySelector('textarea'), A = a.getBoundingClientRect(), cs = getComputedStyle(a), pen = document.createElement('canvas').getContext('2d'); pen.font = cs.font; pen.letterSpacing = cs.letterSpacing
  const sx = A.x + parseFloat(cs.paddingLeft), scritta = pen.measureText(a.placeholder).width, alto = parseFloat(cs.fontSize)
  const zone = [['segnaposto', getComputedStyle(a, '::placeholder').color, sx, A.y + A.height / 2 - alto / 2, scritta, alto], ...(a.value ? [['testo', cs.color, sx, A.y + A.height / 2 - alto / 2, Math.min(A.right - sx, pen.measureText(a.value).width), alto]] : [])]
  for (const b of f.querySelectorAll('button')) { const r = b.getBoundingClientRect(), v = b.querySelector('svg')?.getBoundingClientRect(); if (v?.width && getComputedStyle(b).backgroundColor === 'rgba(0, 0, 0, 0)') zone.push([b.getAttribute('aria-label') ?? 'tasto', getComputedStyle(b).color, v.x, v.y, v.width, v.height]) }
  return zone.map(([nome, col, x, y, w, h]) => {
    const d = g.getImageData(Math.round((x - T.x) * k), Math.round((y - T.y) * k), Math.max(1, Math.round(w * k)), Math.max(1, Math.round(h * k))).data, l = lum(num(col).slice(0, 3)), v = []
    for (let i = 0; i < d.length; i += 4) { const q = d[i + 3] / 255, p = lum([0, 1, 2].map(j => d[i + j] * q + fondo[j] * (1 - q))); v.push((Math.max(l, p) + .05) / (Math.min(l, p) + .05)) }
    v.sort((a, b) => a - b); const p0 = lum(fondo); return [nome, +v[Math.floor(v.length * .02)].toFixed(1), +((Math.max(l, p0) + .05) / (Math.min(l, p0) + .05)).toFixed(1)]
  })
})())`

await send('Runtime.enable'); await send('Network.enable')
await schermo(860, 620, 2); await send('Page.navigate', { url: `${base}/?s=${N}&panel=1&wide=1&t=x` }); await sleep(800)

for (const tema of ['night', 'day']) for (const st of STAGIONI) {
  vuota(true); await apri(st, tema); console.log(`\n${st}, ${tema === 'night' ? 'notte' : 'giorno'}`)
  dice(await forma() === 'intera', 'a chat vuota la scena è intera', await forma())
  for (const [n, c, prima] of JSON.parse(await ev(CONTRASTO))) dice(c >= Math.min(4.5, prima) || (n !== 'segnaposto' && n !== 'testo' && c >= 3), `si legge «${n}»`, `${c} a 1, senza scena ${prima}`)
  // Le parole scritte: il materiale del campo si ritira da dove sono, quindi si misura con una riga vera, dalla prima all'ultima lettera.
  await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'Domani alle sette apro io, tu porta il lievito madre e le ceste' }); await sleep(600)
  { const [n, c, prima] = JSON.parse(await ev(CONTRASTO)).find(z => z[0] === 'testo'); dice(c >= 4.5, `si legge «${n}»`, `${c} a 1, senza scena ${prima}`) }
  // app-stagioni-particolari-31-12: animali e oggetti ci sono anche a grandezza normale. Una riga lunga fino ai tasti passa davanti a tutti quelli che stanno nel campo.
  await send('Input.insertText', { text: ' e se piove si resta sotto il portico fino a mezzogiorno' }); await sleep(600)
  { const [, c, prima] = JSON.parse(await ev(CONTRASTO)).find(z => z[0] === 'testo'); dice(c >= 4.5, 'si legge una riga lunga fino ai tasti', `${c} a 1, senza scena ${prima}`) }
  if (tema === 'day') continue
  await ev(`(a => { a.value = ''; a.dispatchEvent(new Event('input', { bubbles: true })) })(document.querySelector('form.field textarea')); 1`); await fermo()
  const c = await campo()
  dice(await conta(1500) === 0, 'a riposo non disegna')
  await striscia(c); const m = await conta(1000); dice(m > 5, 'col mouse si muove', `${m} disegni al secondo`)
  const q = await fermo(); dice(q > 0, 'poi si ferma da sola', `${q} ms`)
  await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'ciao' }); dice(await conta(700) > 3, 'scrivendo si muove'); dice(await fermo() > 0, 'e si ferma')
  await topo(5, 5)
}

// app-stagioni-bozza-31-12: in chat avviata la scena è quella della bozza. Alberi e casa hanno 70 px tutti loro, la neve passa dietro ai messaggi e il testo si legge.
// Per il contrasto si leggono i punti della tela sotto ogni riga in vista, fusi col fondo della pagina, dopo due secondi di movimento.
const MESSAGGI = `JSON.stringify((() => {
  const t = ${TELA}, f = t.closest('form'), T = t.getBoundingClientRect(), g = t.getContext('2d'), k = t.width / T.width, chat = f.closest('.chat'), F = f.getBoundingClientRect()
  const num = v => (v.match(/[\\d.]+/g) ?? []).map(Number), lum = c => { const [r, g, b] = c.map(v => (v /= 255) <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4); return .2126 * r + .7152 * g + .0722 * b }
  const pieno = e => { for (; e && e !== chat; e = e.parentElement) { const b = num(getComputedStyle(e).backgroundColor); if (b.length === 3 || b[3] > .98) return true } return false }
  let fondo = [0, 0, 0]; for (let e = f; e; e = e.parentElement) { const b = num(getComputedStyle(e).backgroundColor); if (b.length === 3 || b[3] === 1) { fondo = b.slice(0, 3); break } }
  const w = document.createTreeWalker(chat, NodeFilter.SHOW_TEXT), r = document.createRange(); let righe = 0, peggio = 99, quale = '', sotto = 0, dove = ''
  while (w.nextNode()) { const n = w.currentNode, e = n.parentElement; if (!n.nodeValue.trim() || f.contains(e) || !e.checkVisibility({ opacityProperty: true })) continue; r.selectNodeContents(n)
    const s = e.closest('.stage')?.getBoundingClientRect(); for (const q of r.getClientRects()) { if (!q.width || (s && (q.top >= s.bottom || q.bottom <= s.top)) || q.top >= F.top) continue
      if (Math.min(q.bottom, s?.bottom ?? 1e9) > F.top - 60) { sotto++; dove = n.nodeValue.trim().slice(0, 24) }
      if (q.top < T.top || pieno(e) || q.width < 6) continue; righe++; const l = lum(num(getComputedStyle(e).color).slice(0, 3)), p0 = lum(fondo), base = (Math.max(l, p0) + .05) / (Math.min(l, p0) + .05)
      const d = g.getImageData((q.x - T.x) * k | 0, (q.y - T.y) * k | 0, Math.max(1, q.width * k | 0), Math.max(1, q.height * k | 0)).data, v = []
      for (let i = 0; i < d.length; i += 4) { const a = d[i + 3] / 255, p = lum([0, 1, 2].map(j => d[i + j] * a + fondo[j] * (1 - a))); v.push((Math.max(l, p) + .05) / (Math.min(l, p) + .05)) }
      v.sort((a, b) => a - b); const c = v[v.length * .01 | 0]; if (c < Math.min(4.5, base) && c < peggio || peggio === 99) { peggio = c; quale = n.nodeValue.trim().slice(0, 24) + ' (senza scena ' + base.toFixed(1) + ')' } } }
  const o = lista => lista.reduce((s, y) => { const d = g.getImageData(0, (F.top - T.top - y) * k | 0, t.width, 1).data; let n = 0; for (let i = 3; i < d.length; i += 4) if (d[i] > 12) n++; return s + n }, 0)
  return { righe, peggio: +peggio.toFixed(2), quale, sotto, dove, bassi: o([6, 12, 20]), alti: o([90, 110, 130, 150]) }
})())`
console.log('\nin corso')
for (const tema of ['night', 'day']) for (const st of STAGIONI) {
  vuota(false); await apri(st, tema); const nome = `${st}, ${tema === 'night' ? 'notte' : 'giorno'}`
  dice(await forma() === 'intera', `${nome}: la scena è intera`, await forma()); dice(await conta(1500) === 0, `${nome}: a riposo non disegna`)
  await striscia(await campo()); await sleep(1500); const m = JSON.parse(await ev(MESSAGGI))
  dice(m.sotto === 0, `${nome}: nessun testo sopra alberi e casa`, m.sotto ? `${m.sotto}, «${m.dove}»` : ''); dice(m.righe > 0 && m.peggio >= 4.5, `${nome}: i messaggi si leggono`, `${m.righe} righe, la peggiore ${m.peggio} a 1, ${m.quale}`)
  // D'estate di giorno il cielo è vuoto, come nella bozza: le stelle ci sono solo di notte.
  dice(m.bassi > 900 && (m.alti > 8 || nome === 'estate, giorno'), `${nome}: alberi in basso e qualcosa che vola in alto`, `${m.bassi} e ${m.alti} punti`)
}
vuota(false); await apri('inverno'); await ev(`(e => { e.scrollTop = 0 })(document.querySelector('.chat .lines')); 1`); await sleep(500)
dice(JSON.parse(await ev(MESSAGGI)).sotto === 0, 'rileggendo più su nessuna riga finisce sopra gli alberi')
// Le pillole dei Prossimi stanno sopra gli alberi; un allegato resta attaccato al campo, col bordo, e tolto quello la scena torna.
vuota(false); Object.assign(relay.demo.state.sessions.find(x => x.name === N), { state: 'idle', steps: null, context: 82 }); await apri('inverno')
dice(await forma() === 'intera' && await ev(`(a => !!a && a.getBoundingClientRect().bottom <= document.querySelector('form.field').getBoundingClientRect().top - 60)(document.querySelector('.chat .az'))`), 'le pillole stanno sopra gli alberi')
await ev(`(i => { const d = new DataTransfer(); d.items.add(new File([new Uint8Array(9)], 'prova.png', { type: 'image/png' })); i.files = d.files; i.dispatchEvent(new Event('change', { bubbles: true })) })(document.querySelector('form.field input[type=file]')); 1`); await sleep(900)
dice(await forma() === 'bordo' && await ev(`(a => !!a && document.querySelector('form.field').getBoundingClientRect().top - a.getBoundingClientRect().bottom < 12)(document.querySelector('.bar .thumbs'))`), 'con un allegato resta il bordo, e l\'allegato è attaccato al campo', await forma())
await ev(`document.querySelector('.bar .thumbs .x').click(); 1`); await sleep(900); dice(await forma() === 'intera', 'tolto l\'allegato la scena torna', await forma())
await schermo(860, 430, 2); vuota(false); await apri('inverno'); dice(await forma() === 'bordo', 'in un pannello basso resta il bordo', await forma()); await schermo(860, 620, 2)

// app-cielo-master-31-12 (Franz 31/12 16:56, «c'è una linea orizzontale che attraversa il cielo»): nella chat della master il riquadro del campo ha un tono suo, e con la
// scena intera il cielo ci passa sopra. Si confrontano i pixel della pagina subito sopra e subito sotto il bordo del riquadro, su tutta la larghezza.
const SALTO = png => `(async () => {
  const b = await createImageBitmap(new Blob([Uint8Array.from(atob('${png}'), c => c.charCodeAt(0))])), g = new OffscreenCanvas(b.width, b.height).getContext('2d'); g.drawImage(b, 0, 0)
  const d = g.getImageData(0, 0, b.width, b.height).data, m = b.height / 2, tono = (x, y) => { const i = (y * b.width + x) * 4; return (d[i] + d[i + 1] + d[i + 2]) / 3 }, v = []
  for (let x = 8; x < b.width - 8; x++) v.push((tono(x, m + 1) + tono(x, m + 2) + tono(x, m + 3) - tono(x, m - 2) - tono(x, m - 3) - tono(x, m - 4)) / 3)
  return +Math.abs(v.sort((a, b) => a - b)[v.length >> 1]).toFixed(1)
})()`
const RIQUADRO = `document.querySelector('.chat.master > .bar')`
console.log('\nnella chat della master')
for (const tema of ['night', 'day']) for (const st of STAGIONI) {
  vuota(false); await apri(st, tema, '', 'master'); const nome = `${st}, ${tema === 'night' ? 'notte' : 'giorno'}`
  const alto = await ev(`${RIQUADRO} ? Math.round(${RIQUADRO}.getBoundingClientRect().top) : 0`); dice(alto > 0 && await forma() === 'intera', `${nome}: la scena è intera`, await forma()); if (!alto) continue
  await fermo(); const s = await ev(SALTO((await send('Page.captureScreenshot', { format: 'png', clip: { x: 0, y: alto - 6, width: 860, height: 12, scale: 1 } })).result.data))
  dice(s <= 1, `${nome}: il cielo è uno solo, senza riga dove comincia il riquadro`, `${s} livelli di salto`)
  await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'Domani alle sette apro io, tu porta il lievito madre e le ceste' }); await sleep(600)
  for (const [n, c, prima] of JSON.parse(await ev(CONTRASTO))) dice(c >= Math.min(4.5, prima) || (n !== 'segnaposto' && n !== 'testo' && c >= 3), `${nome}: si legge «${n}»`, `${c} a 1, senza scena ${prima}`)
}
await schermo(860, 430, 2); vuota(false); await apri('inverno', 'night', '', 'master')
dice(await forma() === 'bordo' && await ev(`getComputedStyle(${RIQUADRO}).backgroundColor !== getComputedStyle(${RIQUADRO}.parentElement).backgroundColor && getComputedStyle(${RIQUADRO}).backgroundColor !== 'rgba(0, 0, 0, 0)'`), 'in un pannello basso, senza cielo, il riquadro tiene il suo tono', await forma()); await schermo(860, 620, 2)

console.log('\ntasto della stagione')
{
  const T = `document.querySelector('[data-testid=tasto-stagione]')`, M = `document.querySelector('[data-testid=menu-stagioni]')`, tela = () => ev(`${TELA}?.dataset.stagione ?? 'niente'`), segno = () => ev(`${T}?.getAttribute('aria-label') ?? 'niente'`)
  const centro = async (sel) => JSON.parse(await ev(`JSON.stringify((r => r && { x: r.x + r.width / 2, y: r.y + r.height / 2, w: r.width, h: r.height })(${sel}?.getBoundingClientRect()) ?? null)`))
  const tocco = async (p, button = 'left', tieni = 40) => { await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: p.x, y: p.y, button, clickCount: 1 }); await sleep(tieni); await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: p.x, y: p.y, button, clickCount: 1 }); await sleep(900) }
  const tasto = async (key, code = key, vk = 0) => { for (const type of ['keyDown', 'keyUp']) await send('Input.dispatchKeyEvent', { type, key, code, windowsVirtualKeyCode: vk, text: type === 'keyDown' && key === 'Enter' ? '\r' : undefined }); await sleep(250) }
  vuota(false); await apri('inverno'); const p = await centro(T)
  dice(!!p && p.w >= 32 && p.h >= 32, 'il tasto è nel campo, largo 32', JSON.stringify(p))
  if (p) {
    for (const s of ['primavera', 'estate', 'autunno', 'inverno']) { await tocco(p); dice(await tela() === s && (await segno()).toLowerCase().includes(s), `un tocco: ${s}`, await tela()) }
    dice(await ev(`localStorage.getItem('cm.stagione')`) === 'inverno', 'la scelta resta nel browser')
    // Fotogramma per fotogramma: il menu nasce dal tasto e cresce dentro il posto che poi occupa (un rimbalzo di pochi pixel va bene), e ogni segno sta nella sua voce.
    await ev(`window.__nasce = []; (g => g(g))(g => { const m = ${M}; if (m) { const r = m.getBoundingClientRect(); __nasce.push([r.left, r.top, r.right, r.bottom]) } if (__nasce.length < 90) requestAnimationFrame(() => g(g)) }); 1`)
    await tocco(p, 'left', 700); dice(await ev(`!!${M}`) && await tela() === 'inverno', 'tenuto premuto apre il menu e non cambia stagione')
    const nasce = JSON.parse(await ev(`JSON.stringify(__nasce)`)), fine = nasce.at(-1), fuori = nasce.filter(r => r[0] < fine[0] - 14 || r[1] < fine[1] - 14 || r[2] > fine[2] + 14 || r[3] > Math.max(fine[3], p.y + p.h / 2) + 14)
    dice(nasce.length > 20 && !fuori.length, 'il menu cresce al suo posto', `${fuori.length} di ${nasce.length} fuori, il primo ${JSON.stringify(nasce[0]?.map(Math.round))}, alla fine ${JSON.stringify(fine?.map(Math.round))}`)
    dice(await ev(`[...${M}.querySelectorAll('button')].every(b => { const s = b.querySelector('svg').getBoundingClientRect(), r = b.getBoundingClientRect(), n = b.querySelector('.nome').getBoundingClientRect(); return s.top >= r.top && s.bottom <= r.bottom && s.left >= r.left && s.right < n.left })`), 'ogni segno sta nella sua voce, prima del nome')
    dice(await ev(`[...${M}?.querySelectorAll('[role=menuitemradio]') ?? []].map(b => b.innerText.trim()).join(', ')`) === 'Segue la data, Inverno, Primavera, Estate, Autunno, Spenta', 'le sei voci', await ev(`${M}?.innerText.replace(/\\s+/g, ' ')`))
    dice(await ev(`document.activeElement?.dataset.stagione + ' ' + document.activeElement?.getAttribute('aria-checked')`) === 'inverno true', 'il fuoco sta sulla voce attiva')
    await tasto('ArrowDown', 'ArrowDown', 40); await tasto('ArrowDown', 'ArrowDown', 40); await tasto('Enter', 'Enter', 13); await sleep(900); dice(await tela() === 'estate' && !(await ev(`!!${M}`)), 'dalla tastiera: due frecce e Invio, estate', await tela()); dice(await ev(`document.activeElement === ${T}`), 'il fuoco torna al tasto')
    await tocco(p, 'right'); dice(await ev(`!!${M}`), 'il tasto destro apre il menu'); await tasto('Escape', 'Escape', 27); await sleep(300); dice(!(await ev(`!!${M}`)), 'Esc lo chiude')
    await tocco(p, 'right'); await ev(`${M}?.querySelector('[data-stagione=spenta]')?.click(); 1`); await sleep(900); dice(await tela() === 'niente', 'Spenta toglie la scena', await tela()); await tocco(p); dice(await tela() === 'estate', 'un tocco la riaccende', await tela())
    await tocco(p, 'right'); await ev(`${M}?.querySelector('[data-stagione=data]')?.click(); 1`); await sleep(900); dice(await ev(`localStorage.getItem('cm.stagione')`) === null, 'Segue la data toglie la scelta')
    await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'ciao' }); await sleep(200); dice(!(await ev(`!!${T}`)), 'mentre si scrive lascia il posto')
  }
  await schermo(400, 760, 2); vuota(false); await apri('inverno'); dice(!(await ev(`!!${T}`)), 'sotto 420 px non è nel campo'); await ev(`document.querySelector('form.field .plus').click(); 1`); await sleep(500); const q = await ev(`(b => { b?.click(); return !!b })(document.querySelector('[data-testid=stagione-nel-piu]'))`); await sleep(500); dice(q && await ev(`!!${M}`), 'sta nel menu «+»')
  const box = await centro(M); dice(!!box && box.x - box.w / 2 >= 0 && box.x + box.w / 2 <= 400, 'e il menu sta dentro lo schermo'); await schermo(860, 620, 2)
}

console.log('\ninvio')
vuota(true); await apri('inverno'); await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'buongiorno' }); await fermo()
for (const type of ['keyDown', 'keyUp']) await send('Input.dispatchKeyEvent', { type, key: 'Enter', code: 'Enter', windowsVirtualKeyCode: 13, text: type === 'keyDown' ? '\r' : undefined })
dice(await conta(800) > 3, 'all\'invio si muove'); dice(await fermo() > 0, 'e si ferma')

console.log('\ncon due dita')
const punti = []
// Sul computer il browser arriva a 4 volte; a 5 ci si arriva sul telefono.
for (const [z, telefono] of [[1], [1.4], [2], [4], [1, true], [5, true]]) {
  await schermo(...(telefono ? [412, 800, 2.6, true] : [860, 620, 2])); vuota(true); await apri('primavera'); const c = await campo(), dpr = telefono ? 2.6 : 2
  if (z > 1 && telefono) { await send('Emulation.setPageScaleFactor', { pageScaleFactor: z }); await sleep(200); await ev(`document.querySelector('form.field').scrollIntoView(); 1`); await sleep(500) }
  else if (z > 1) { await send('Input.synthesizePinchGesture', { x: c.x + c.w * .3, y: c.y - 10, scaleFactor: z, relativeSpeed: 1200, gestureSourceType: 'mouse' }); await sleep(500) }
  const v = JSON.parse(await ev(`JSON.stringify((t => ({ w: t.width, h: t.height, k: t.width / parseFloat(t.style.width), s: visualViewport.scale, f: t.dataset.forma }))(${TELA}))`)); punti.push(v.w * v.h / (dpr * dpr))
  dice(v.f === 'intera' && Math.abs(v.s - z) < .02 && Math.abs(v.k - Math.min(v.k > 11 ? v.k : 99, dpr * z)) < .1, `${telefono ? 'telefono, ' : ''}a ${z} volte la tela è nitida`, `${v.k.toFixed(1)} punti per pixel, ${v.w} × ${v.h}, ${(v.w * v.h * 4 / 1048576).toFixed(1)} MB, scala ${v.s.toFixed(2)}, ${v.f}`)
  dice(await conta(1000) === 0, `a ${z} volte, a riposo, non disegna`)
}
dice(Math.max(...punti) <= 860 * 620 * 1.7, 'la tela non cresce con lo zoom oltre lo schermo')
await schermo(860, 620, 2)

console.log('\nsenza lampi')
// La tela che cambia misura si svuota: dopo ogni fotogramma mostrato deve avere già il suo disegno, anche mentre la scena si muove.
vuota(true); await apri('inverno'); await striscia(await campo())
const vuoti = await ev(`new Promise(fine => { const a = document.querySelector('form.field textarea'), t = ${TELA}, g = t.getContext('2d'); let n = 0, v = 0, misure = new Set()
  const giro = () => { a.value = n % 6 < 3 ? 'uno' : 'uno\\ndue\\ntre'; a.dispatchEvent(new Event('input', { bubbles: true }))
    requestAnimationFrame(() => setTimeout(() => { misure.add(t.height); const d = g.getImageData(0, t.height * .3 | 0, t.width, t.height * .5 | 0).data; let pieno = false; for (let i = 3; i < d.length && !pieno; i += 64) pieno = d[i] > 0; if (!pieno) v++; if (++n < 60) giro(); else fine(JSON.stringify([v, misure.size])) })) }
  giro() })`).then(JSON.parse)
dice(vuoti[1] > 1 && vuoti[0] === 0, 'il campo che cresce non fa sparire la scena', `${vuoti[0]} fotogrammi vuoti su 60, ${vuoti[1]} altezze`)

console.log('\nferma')
await ridotto(true); vuota(true); await apri('autunno'); dice(await forma() === 'intera', 'col movimento ridotto la scena c\'è'); await striscia(await campo()); await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'ciao' }); dice(await conta(1000) === 0, 'e resta ferma'); await ridotto(false); vuota(true)
await apri('autunno'); await striscia(await campo()); dice(await conta(400) > 3, 'si muove'); await ev(`Object.defineProperty(document, 'hidden', { configurable: true, get: () => true }); document.dispatchEvent(new Event('visibilitychange')); 1`); dice(await conta(1000) === 0, 'con la scheda nascosta si ferma subito')
await apri('autunno'); await striscia(await campo()); await ev(`document.querySelector('form.field').closest('.bar').style.visibility = 'hidden'; 1`); await fermo(); await striscia(await campo()); dice(await conta(700) === 0, 'col campo nascosto il mouse non la sveglia')

console.log('\ninterruttore')
await apri('estate', 'night', `localStorage.setItem('cm.stagioni', 'no')`)
dice(!(await ev(`!!${TELA}`)), 'spenta non c\'è nessuna tela')
dice(!(await ev(`performance.getEntriesByType('resource').some(r => /stagioniMotore/.test(r.name))`)), 'e il codice non si scarica')
await apri('estate'); const r = JSON.parse(await ev(`JSON.stringify((() => { const m = performance.getEntriesByType('resource').find(r => /stagioniMotore/.test(r.name)); return { m: m?.startTime ?? -1, l: performance.timing.loadEventEnd - performance.timing.navigationStart } })())`))
dice(r.m > r.l, 'accesa, il codice arriva dopo la pagina', `${Math.round(r.m)} ms, la pagina a ${Math.round(r.l)}`)
await schermo(340, 700, 2); await apri('estate'); dice(await forma() === 'intera', 'a 340 px la scena c\'è')

console.log(rotte ? `\n${rotte} regole rotte` : '\ntutto a posto')
await close(rotte ? 1 : 0)
