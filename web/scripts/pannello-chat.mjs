// Il pannello del desktop non resta su una chat vecchia (app-pannello-chat-ferma-30-12, Franz 30/12 12:00). Serve la pagina costruita da un relay finto,
// con i dati della demo, e cambia chat con `location.hash` come fa il pannello, mentre una sessione si chiude. In ogni passo l'indirizzo, la chat davanti e chi
// riceve il messaggio devono essere la stessa sessione. Sul codice del 30/12 il caso «voce doppia» si ferma: indirizzo e letture vanno alla sessione
// scelta, la chat davanti resta quella di prima per tutti i cambi che seguono.
//   npx vite build --outDir <dist> && node scripts/pannello-chat.mjs <dist>       exit 1 se qualcosa non torna
import { spawn } from 'node:child_process'
import { existsSync, mkdtempSync, readFileSync, rmSync, statSync } from 'node:fs'
import { createServer } from 'node:http'
import { tmpdir } from 'node:os'
import { extname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { createServer as vite } from 'vite'

const web = fileURLToPath(new URL('..', import.meta.url)), dist = process.argv[2] ?? join(web, 'dist')
const sleep = ms => new Promise(r => setTimeout(r, ms))
const v = await vite({ root: web, server: { middlewareMode: true, hmr: false, watch: null }, appType: 'custom', logLevel: 'error', optimizeDeps: { noDiscovery: true } })
const { DemoTransport } = await v.ssrLoadModule('/src/lib/demoTransport.ts')

// Il relay finto: stato e comandi della demo; `gone` toglie una sessione dallo stato, `spoil` guasta una risposta.
const TYPES = { '.js': 'text/javascript', '.css': 'text/css', '.html': 'text/html', '.json': 'application/json', '.woff2': 'font/woff2', '.svg': 'image/svg+xml', '.png': 'image/png' }
let demo, gone, spoil, log
const streams = new Set()
const state = () => ({ ...demo.state, sessions: demo.state.sessions.filter(x => !gone.has(x.name)) })
const push = () => { for (const r of streams) r.write(`event: state\ndata: ${JSON.stringify(state())}\n\n`) }
const fresh = bad => { demo = new DemoTransport(); gone = new Set(); spoil = bad; log = []; demo.subscribe(push) }
fresh(null)
const srv = createServer(async (q, r) => {
  const path = new URL(q.url, 'http://x').pathname, J = (b, s = 200) => { r.writeHead(s, { 'Content-Type': 'application/json' }); r.end(JSON.stringify(b)) }
  if (path === '/api/stream') { r.writeHead(200, { 'Content-Type': 'text/event-stream' }); streams.add(r); q.on('close', () => streams.delete(r)); r.write(`event: state\ndata: ${JSON.stringify(state())}\n\n`); return }
  if (path === '/api/state') return J(state())
  if (path === '/api/events') return J(demo.world.events)
  if (path === '/api/cmd') {
    let b = ''; for await (const c of q) b += c
    const c = JSON.parse(b); log.push(c); await sleep(60)
    if (gone.has(c.session)) return J({ id: c.id, ok: false, text: `no session ${c.session}`, at: 0 })
    const a = structuredClone(await demo.send(c))
    if (spoil && c.op === 'transcript' && a.ok) { const p = JSON.parse(a.text); spoil(p, c.session); a.text = JSON.stringify(p) }
    return J(a)
  }
  const f = join(dist, path === '/' ? 'index.html' : path)
  if (path.startsWith('/api/') || !existsSync(f) || statSync(f).isDirectory()) return J({ error: 'no' }, 404)
  r.writeHead(200, { 'Content-Type': TYPES[extname(f)] ?? 'application/octet-stream' }); r.end(readFileSync(f))
})
await new Promise(r => srv.listen(0, '127.0.0.1', r))
const base = `http://localhost:${srv.address().port}`

const exe = [process.env.CHROME, 'C:/Program Files/Google/Chrome/Application/chrome.exe', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  '/usr/bin/google-chrome', '/usr/bin/chromium', '/usr/bin/chromium-browser', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'].find(p => p && existsSync(p))
if (!exe) { console.error('Nessun browser Chromium: CHROME=<percorso>'); process.exit(2) }
const port = 9300 + Math.floor(Math.random() * 600), dir = mkdtempSync(join(tmpdir(), 'pannello-chat-'))
const browser = spawn(exe, ['--headless=new', '--disable-gpu', '--no-first-run', `--remote-debugging-port=${port}`, `--user-data-dir=${dir}`, '--window-size=860,760', 'about:blank'], { stdio: 'ignore' })
const close = async code => { browser.kill(); srv.closeAllConnections(); srv.close(); await v.close(); await sleep(500); try { rmSync(dir, { recursive: true, force: true, maxRetries: 5 }) } catch {} process.exit(code) }
let ws
for (let i = 0; i < 60 && !ws; i++) { await sleep(300); try { ws = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t => t.type === 'page')?.webSocketDebuggerUrl } catch {} }
if (!ws) { console.error('Il browser non risponde'); await close(2) }
const sock = new WebSocket(ws); await new Promise(r => (sock.onopen = r))
let id = 0; const wait = {}
sock.onmessage = m => { const d = JSON.parse(m.data); if (d.id && wait[d.id]) { wait[d.id](d); delete wait[d.id] } }
const send = (method, params = {}) => new Promise(r => { const i = ++id; wait[i] = r; sock.send(JSON.stringify({ id: i, method, params })) })
const ev = async e => (await send('Runtime.evaluate', { expression: e, returnByValue: true, awaitPromise: true })).result?.result?.value
await send('Page.enable'); await send('Emulation.setFocusEmulationEnabled', { enabled: true })

const FRONT = `[...document.querySelectorAll('[data-panel]')].find(e => !e.inert)`
const look = async () => JSON.parse(await ev(`(() => { const f = ${FRONT}; return JSON.stringify({ url: new URLSearchParams(location.search).get('s'), front: f?.dataset.panel ?? null, broken: !!f?.querySelector('[data-testid=chat-rotta] button'), field: !!f?.querySelector('textarea') }) })()`) ?? '{}')
const go = n => ev(`location.hash = ${JSON.stringify(encodeURIComponent(n))}; 1`)
const type = async text => {
  await ev(`(() => { const a = ${FRONT}?.querySelector('textarea'); if (!a) return; a.focus(); a.value = ${JSON.stringify(text)}; a.dispatchEvent(new Event('input', { bubbles: true })) })()`); await sleep(250)
  await ev(`${FRONT}?.querySelector('.psend')?.click()`); await sleep(500)
}
let bad = 0
const say = (ok, what, x) => { if (!ok) bad++; console.log(ok ? 'ok' : 'NO', what.padEnd(58), x ? JSON.stringify(x) : '') }
const start = async spoiled => { fresh(spoiled); await send('Page.navigate', { url: 'about:blank' }); await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await ev('localStorage.clear()'); await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await sleep(2500) }
// Al quinto passo si torna su una chat che non è più montata (restano le ultime tre), e intanto un'altra sessione si chiude.
const TOUR = ['admin-panel', 'payments-api', 'storefront', 'pricing-page', 'admin-panel', 'payments-api', 'storefront']
const tour = async (what, broken = () => false) => {
  for (const [i, n] of TOUR.entries()) {
    await go(n); if (i === 4) { gone.add('blog'); push() }
    await sleep(broken(n) ? 1500 : 900)
    const x = await look(); say(x.url === n && x.front === n && x.broken === broken(n) && x.field === !broken(n), `${what}: ${n}${i === 4 ? ', mentre blog si chiude' : ''}`, x)
  }
}

await start(null); await tour('chat sane')
await start(p => { if (p.entries?.length) p.entries.push(p.entries.at(-1)) }); await tour('voce doppia')
await type('ciao'); say(log.filter(c => c.op === 'prompt').map(c => c.session).join() === 'storefront', 'voce doppia: il messaggio va a chi si vede', log.filter(c => c.op === 'prompt').map(c => c.session))
await start((p, n) => { if (n === 'admin-panel') for (const e of p.entries) e.text = { rotto: 1 } }); await tour('voce illeggibile', n => n === 'admin-panel')

// La chat davanti messa sbagliata a mano, come se il disegno si fosse fermato per un altro motivo.
await start(null); await go('pricing-page'); await sleep(900); await go('storefront'); await sleep(900)
await ev(`window.prima = 1; for (const e of document.querySelectorAll('[data-panel]')) { e.inert = e.dataset.panel !== 'pricing-page'; e.classList.toggle('pback', e.inert) }`)
await type('messaggio fermato'); await sleep(2500)
say(!log.some(c => c.op === 'prompt'), 'chat davanti sbagliata: il messaggio non parte')
say(await ev('window.prima') == null, 'chat davanti sbagliata: la pagina si ricarica')
const x = await look(); say(x.front === 'storefront' && await ev(`${FRONT}.querySelector('textarea').value`) === 'messaggio fermato', 'il testo resta nel campo della sessione scelta', x)
console.log(bad ? `${bad} controlli non tornano` : 'tutto torna')
await close(bad ? 1 : 0)
