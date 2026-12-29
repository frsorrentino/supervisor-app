// Le distanze fra il tasto di destra e il bordo del campo dove si scrive (app-campo-pillola-29-12, Franz 29/12 13:23: «arrotondiamola in modo
// che abbia il bordo equidistante dal tasto di destra»), misurate nella pagina vera. Con la demo avviata (`npm run dev`) apre un browser
// Chromium senza finestra e misura sopra (a una riga), sotto, a destra e nell'angolo, a una e a tre righe, col campo attivo e no, a tre
// larghezze e con ogni tasto che può stare a destra; per il + anche a sinistra. Prima della modifica: 8, 8, 9 e 14,5.
//   node scripts/campo-pillola.mjs [url-della-demo]       exit 1 se una distanza si scosta di più di mezzo pixel
//   --foto=<cartella>   salva anche il campo, di notte e di giorno
// Il browser: CHROME=<percorso> oppure Chrome o Edge nei posti soliti, come zoom-pan.mjs.
import { spawn } from 'node:child_process'
import { existsSync, mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const args = process.argv.slice(2)
const base = args.find(a => !a.startsWith('--')) ?? 'http://localhost:4237'
const foto = args.find(a => a.startsWith('--foto='))?.slice(7)
if (foto) mkdirSync(foto, { recursive: true })
const exe = [process.env.CHROME, 'C:/Program Files/Google/Chrome/Application/chrome.exe', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  '/usr/bin/google-chrome', '/usr/bin/chromium', '/usr/bin/chromium-browser', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'].find(p => p && existsSync(p))
if (!exe) { console.error('Nessun browser Chromium: CHROME=<percorso>'); process.exit(2) }
const port = 9300 + Math.floor(Math.random() * 600), dir = mkdtempSync(join(tmpdir(), 'campo-pillola-'))
const browser = spawn(exe, ['--headless=new', '--disable-gpu', '--no-first-run', `--remote-debugging-port=${port}`, `--user-data-dir=${dir}`, '--hide-scrollbars', 'about:blank'], { stdio: 'ignore' })
const sleep = ms => new Promise(r => setTimeout(r, ms))
const chiudi = async code => { browser.kill(); await sleep(500); try { rmSync(dir, { recursive: true, force: true, maxRetries: 5 }) } catch {} process.exit(code) }
let ws
for (let i = 0; i < 60 && !ws; i++) { await sleep(300); try { ws = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t => t.type === 'page')?.webSocketDebuggerUrl } catch {} }
if (!ws) { console.error('Il browser non risponde'); await chiudi(2) }
const sock = new WebSocket(ws); await new Promise(r => (sock.onopen = r))
let id = 0; const wait = {}
sock.onmessage = m => { const d = JSON.parse(m.data); if (d.id && wait[d.id]) { wait[d.id](d); delete wait[d.id] } }
const send = (method, params = {}) => new Promise(r => { const i = ++id; wait[i] = r; sock.send(JSON.stringify({ id: i, method, params })) })
const ev = async e => { const r = await send('Runtime.evaluate', { expression: e, returnByValue: true, awaitPromise: true }); if (r.result?.exceptionDetails) throw Error(r.result.exceptionDetails.exception?.description); return r.result?.result?.value }

// Il campo della sessione che si vede; il bordo è dentro il rettangolo, quindi le distanze sono dal filo esterno.
const CAMPO = `[...document.querySelectorAll('form.field')].find(f => f.checkVisibility({ visibilityProperty: true }) && f.getBoundingClientRect().width > 200 && f.getBoundingClientRect().left >= 0 && f.getBoundingClientRect().right <= innerWidth)`
const misura = () => ev(`(() => {
  const f = ${CAMPO}, F = f.getBoundingClientRect(), R = Math.min(parseFloat(getComputedStyle(f).borderBottomRightRadius), F.height / 2)
  // Nell'angolo: dal centro del tasto, in diagonale, fino al filo del bordo (la curva, o il lato se lo incontra prima), meno il raggio del tasto.
  const diagonale = (x, y) => { const s = x + y - 2 * R, p = (x - R) ** 2 + (y - R) ** 2 - R * R, a = (s + Math.sqrt(s * s - 2 * p)) / 2
    return (x - a <= R + .01 && y - a <= R + .01 ? a : Math.min(x, y)) * Math.SQRT2 }
  const uno = (b, destra) => { const B = b.getBoundingClientRect(), r = B.height / 2, x = destra ? F.right - (B.right - r) : B.left + r - F.left, y = F.bottom - (B.bottom - r)
    return { sopra: B.top - F.top, sotto: F.bottom - B.bottom, lato: destra ? F.right - B.right : B.left - F.left, angolo: diagonale(x, y) - r } }
  const tasti = [...f.querySelectorAll(':scope > .round, :scope > .reopen')], ultimo = tasti.pop()
  const testo = f.querySelector('textarea').getBoundingClientRect()
  return { alto: F.height, tasto: ultimo.className.replace(/svelte-\\S+/g, '').trim(), attivo: f.matches(':focus-within'), destro: uno(ultimo, true), piu: uno(f.querySelector('.plus'), false),
    fila: [...f.querySelectorAll(':scope > .round, :scope > .atwrap, :scope > .use')].map(b => F.bottom - b.getBoundingClientRect().bottom), testo: (testo.top - F.top) - (F.bottom - testo.bottom) }
})()`)
const scrivi = async v => { await ev(`(() => { const a = (${CAMPO}).querySelector('textarea'); a.value = ${JSON.stringify(v)}; a.dispatchEvent(new Event('input', { bubbles: true })); return 1 })()`); await sleep(700) }
const fuoco = async si => { await ev(`(() => { const a = (${CAMPO}).querySelector('textarea'); ${si ? 'a.focus()' : 'document.activeElement?.blur()'}; return 1 })()`); await sleep(350) }
const scatta = async nome => { if (!foto) return
  const c = JSON.parse(await ev(`JSON.stringify((() => { const r = (${CAMPO}).getBoundingClientRect(); return { x: Math.max(0, r.x - 12), y: r.y - 12, width: r.width + 24, height: r.height + 24, scale: 1 } })())`))
  writeFileSync(join(foto, `${nome}.png`), Buffer.from((await send('Page.captureScreenshot', { format: 'png', clip: c })).result.data, 'base64')) }

const TRE = "Controlla le tre pagine di ieri.\nDimmi quali immagini mancano\ne prepara l'elenco."
let rotte = 0, viste = 0
const giudica = (dove, m, righe) => {
  const storti = [], sola = m.alto < 60 // il suggerimento della master, dove è stretto, va a capo anche a campo vuoto
  const vicino = (n, v, d) => { viste++; if (Math.abs(v - d) > 0.5) storti.push(`${n} ${v.toFixed(1)} invece di ${d}`) }
  for (const [n, q, d] of [['destro', m.destro, 8], ['+', m.piu, 6]]) { if (sola) vicino(`${n} sopra`, q.sopra, d); vicino(`${n} sotto`, q.sotto, d); vicino(`${n} di lato`, q.lato, d); vicino(`${n} nell'angolo`, q.angolo, d) }
  for (const b of m.fila) vicino('un altro tasto sotto', b, 8)
  vicino('testo fuori centro', m.testo, 0)
  if (righe) vicino('righe', sola ? 1 : 3, righe)
  if (storti.length) rotte++
  console.log(storti.length ? 'NO' : 'ok', dove.padEnd(46), `[${m.tasto}]`.padEnd(24), `alto ${m.alto}`, storti.join('; '))
}
await send('Page.enable')
await send('Emulation.setFocusEmulationEnabled', { enabled: true })
for (const w of [360, 760, 1140]) for (const s of ['storefront', 'payments-api', 'design-system', 'master']) for (const tema of foto && s === 'storefront' ? ['dark', 'light'] : ['dark']) {
  await send('Emulation.setDeviceMetricsOverride', { width: w, height: 820, deviceScaleFactor: 2, mobile: false })
  await send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-color-scheme', value: tema }] })
  await send('Page.navigate', { url: `${base}/?s=${s}&panel=1&wide=1` })
  let c = false; for (let i = 0; i < 200 && !c; i++) { await sleep(300); try { c = await ev(`!!(${CAMPO})`) } catch {} }
  if (!c) { console.log('NO', w, s, 'il campo non c\'è'); rotte++; continue }
  await sleep(900)
  for (const [righe, v] of [[0, ''], [1, 'Controlla'], [3, TRE]]) { await scrivi(v); for (const si of [false, true]) { await fuoco(si)
    giudica(`${w} ${s} ${v ? righe + (righe === 1 ? ' riga' : ' righe') : 'vuoto'}${si ? ', attivo' : ''}${tema === 'light' ? ', giorno' : ''}`, await misura(), righe)
    if (si) await scatta(`${w}-${s}-${v ? righe : 0}-${tema}`) } }
}
console.log(rotte ? `${rotte} casi fuori misura` : `tutte a posto: ${viste} misure`)
await chiudi(rotte ? 1 : 0)
