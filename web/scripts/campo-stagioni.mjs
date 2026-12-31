// app-campo-stagioni-30-12: la scena della stagione nel campo, provata nella pagina vera col relay finto (pagina-finta.mjs). Conta i disegni avvolgendo `clearRect`:
// a riposo devono essere zero, col mouse, la scrittura e l'invio devono esserci e poi finire. Guarda anche la forma (intera a chat vuota, bordo in corso), il
// contrasto di quello che si legge sopra la scena, i punti della tela con due dita, l'interruttore, il movimento ridotto e quando si scarica il codice.
//   node scripts/campo-stagioni.mjs <cartella della build>       exit 1 se una regola non vale; dura circa tre minuti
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
async function apri(stagione, tema = 'night', altro = '') {
  // Vuoto anche il browser: ricorda i messaggi appena mandati e le chat viste, e la chat non sarebbe più vuota.
  await ev(`localStorage.clear(); sessionStorage.clear(); 1`); await send('Storage.clearDataForOrigin', { origin: base, storageTypes: 'indexeddb,cache_storage' })
  await send('Page.navigate', { url: `${base}/version.json` }); await ev(`localStorage.clear(); localStorage.setItem('cm.primaSeen', '1'); localStorage.setItem('cm.stagione', '${stagione}'); localStorage.setItem('cm.theme', '${tema}'); ${altro}; 1`)
  await send('Page.navigate', { url: `${base}/?s=${N}&panel=1&wide=1&t=x` })
  for (let i = 0; i < 40 && !(await ev(`!!${TELA}`)); i++) await sleep(150)
  await sleep(1200)
  if (await ev(`!!document.querySelector('form.field')?.closest('[inert]') || !document.querySelector('form.field')`)) dice(false, 'la chat è davanti')
}
const conta = async ms => { const a = await ev('__d'); await sleep(ms); return (await ev('__d')) - a }
const forma = () => ev(`${TELA}?.dataset.forma ?? 'niente'`)
const campo = async () => JSON.parse(await ev(`JSON.stringify((r => ({ x: r.x, y: r.y, w: r.width, h: r.height }))(document.querySelector('form.field').getBoundingClientRect()))`))
const topo = (x, y) => send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
const striscia = async c => { for (let i = 0; i < 14; i++) { await topo(c.x + c.w * (.2 + i * .04), c.y - 12 + (i % 3) * 5); await sleep(24) } }
const fermo = async () => { for (let i = 0; i < 40; i++) if (await conta(400) === 0) return (i + 1) * 400; return 0 }

// Il contrasto peggiore dietro una scritta: i punti della tela sopra il fondo della pagina, sotto ogni segno del campo.
const CONTRASTO = `JSON.stringify((() => {
  const t = ${TELA}, f = t.closest('form'), g = t.getContext('2d'), T = t.getBoundingClientRect(), k = t.width / T.width
  const num = v => v.match(/[\\d.]+/g).map(Number), lum = c => { const [r, g, b] = c.map(v => (v /= 255) <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4); return .2126 * r + .7152 * g + .0722 * b }
  let fondo = [0, 0, 0]; for (let e = f; e; e = e.parentElement) { const b = num(getComputedStyle(e).backgroundColor); if (b.length === 3 || b[3] === 1) { fondo = b.slice(0, 3); break } }
  const a = f.querySelector('textarea'), A = a.getBoundingClientRect(), cs = getComputedStyle(a), pen = document.createElement('canvas').getContext('2d'); pen.font = cs.font; pen.letterSpacing = cs.letterSpacing
  const sx = A.x + parseFloat(cs.paddingLeft), scritta = pen.measureText(a.placeholder).width, alto = parseFloat(cs.fontSize)
  const zone = [['segnaposto', getComputedStyle(a, '::placeholder').color, sx, A.y + A.height / 2 - alto / 2, scritta, alto], ['testo', cs.color, sx, A.y + A.height / 2 - alto / 2, A.right - sx, alto]]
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
  if (tema === 'day') continue
  const c = await campo()
  dice(await conta(1500) === 0, 'a riposo non disegna')
  await striscia(c); const m = await conta(1000); dice(m > 5, 'col mouse si muove', `${m} disegni al secondo`)
  const q = await fermo(); dice(q > 0, 'poi si ferma da sola', `${q} ms`)
  await ev(`document.querySelector('form.field textarea').focus(); 1`); await send('Input.insertText', { text: 'ciao' }); dice(await conta(700) > 3, 'scrivendo si muove'); dice(await fermo() > 0, 'e si ferma')
  await topo(5, 5)
}

console.log('\nin corso')
for (const st of STAGIONI) { vuota(false); await apri(st); dice(await forma() === 'bordo', `${st}: resta il bordo`, await forma()); dice(await conta(1200) === 0, `${st}: a riposo non disegna`) }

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
