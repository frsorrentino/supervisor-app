// La pagina costruita, servita da un relay finto coi dati della demo e aperta in un Chromium senza finestra: la usano pannello-chat.mjs, copia-chat.mjs e cambio-sessione.mjs.
// La cartella della build è il primo argomento (di base `dist`).
import { spawn } from 'node:child_process'
import { existsSync, mkdtempSync, readFileSync, rmSync, statSync } from 'node:fs'
import { createServer } from 'node:http'
import { tmpdir } from 'node:os'
import { extname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { createServer as vite } from 'vite'

const web = fileURLToPath(new URL('..', import.meta.url)), dist = process.argv[2] ?? join(web, 'dist')
export const sleep = ms => new Promise(r => setTimeout(r, ms))
const v = await vite({ root: web, server: { middlewareMode: true, hmr: false, watch: null }, appType: 'custom', logLevel: 'error', optimizeDeps: { noDiscovery: true } })
const { DemoTransport } = await v.ssrLoadModule('/src/lib/demoTransport.ts')

// Il relay finto: stato e comandi della demo; `gone` toglie una sessione dallo stato, `spoil` guasta una risposta, `slow` ritarda la chat di una sessione.
const TYPES = { '.js': 'text/javascript', '.css': 'text/css', '.html': 'text/html', '.json': 'application/json', '.woff2': 'font/woff2', '.svg': 'image/svg+xml', '.png': 'image/png' }
export const relay = { demo: null, gone: new Set(), spoil: null, log: [], slow: {} }
const streams = new Set()
const state = () => ({ ...relay.demo.state, sessions: relay.demo.state.sessions.filter(x => !relay.gone.has(x.name)) })
export const push = () => { for (const r of streams) r.write(`event: state\ndata: ${JSON.stringify(state())}\n\n`) }
export const fresh = (bad = null) => { Object.assign(relay, { demo: new DemoTransport(), gone: new Set(), spoil: bad, log: [], slow: {} }); relay.demo.subscribe(push) }
fresh()
const srv = createServer(async (q, r) => {
  const path = new URL(q.url, 'http://x').pathname, J = (b, s = 200) => { r.writeHead(s, { 'Content-Type': 'application/json' }); r.end(JSON.stringify(b)) }
  if (path === '/api/stream') { r.writeHead(200, { 'Content-Type': 'text/event-stream' }); streams.add(r); q.on('close', () => streams.delete(r)); r.write(`event: state\ndata: ${JSON.stringify(state())}\n\n`); return }
  if (path === '/api/state') return J(state())
  if (path === '/api/events') return J(relay.demo.world.events)
  if (path === '/api/cmd') {
    let b = ''; for await (const c of q) b += c
    const c = JSON.parse(b); relay.log.push(c); await sleep(c.op === 'transcript' && relay.slow[c.session] || 60)
    if (relay.gone.has(c.session)) return J({ id: c.id, ok: false, text: `no session ${c.session}`, at: 0 })
    const a = structuredClone(await relay.demo.send(c))
    if (relay.spoil && c.op === 'transcript' && a.ok) { const p = JSON.parse(a.text); relay.spoil(p, c.session); a.text = JSON.stringify(p) }
    return J(a)
  }
  const f = join(dist, path === '/' ? 'index.html' : path)
  if (path.startsWith('/api/') || !existsSync(f) || statSync(f).isDirectory()) return J({ error: 'no' }, 404)
  r.writeHead(200, { 'Content-Type': TYPES[extname(f)] ?? 'application/octet-stream' }); r.end(readFileSync(f))
})
await new Promise(r => srv.listen(0, '127.0.0.1', r))
export const base = `http://localhost:${srv.address().port}`

const exe = [process.env.CHROME, 'C:/Program Files/Google/Chrome/Application/chrome.exe', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  '/usr/bin/google-chrome', '/usr/bin/chromium', '/usr/bin/chromium-browser', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'].find(p => p && existsSync(p))
if (!exe) { console.error('Nessun browser Chromium: CHROME=<percorso>'); process.exit(2) }
const port = 9300 + Math.floor(Math.random() * 600), dir = mkdtempSync(join(tmpdir(), 'pagina-finta-'))
const browser = spawn(exe, ['--headless=new', ...(process.env.CHROME_FLAGS ?? '--disable-gpu').split(' '), '--no-first-run', `--remote-debugging-port=${port}`, `--user-data-dir=${dir}`, '--window-size=860,760', 'about:blank'], { stdio: 'ignore' })
// Il browser è un processo a parte: se la prova viene interrotta o si rompe prima di `close`, senza questo resta acceso da solo con la sua cartella. I suoi processi ci
// scrivono ancora per un attimo: si toglie finché non c'è più, al massimo due secondi. In `exit` si può solo aspettare fermi.
process.on('exit', () => {
  browser.kill('SIGKILL')
  for (let i = 0; i < 40 && existsSync(dir); i++) { try { rmSync(dir, { recursive: true, force: true }) } catch {} Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 50) }
})
for (const [segnale, code] of [['SIGINT', 130], ['SIGTERM', 143]]) process.on(segnale, () => process.exit(code))
export const close = async code => { browser.kill(); srv.closeAllConnections(); srv.close(); await v.close(); await sleep(500); try { rmSync(dir, { recursive: true, force: true, maxRetries: 5 }) } catch {} process.exit(code) }
let ws
for (let i = 0; i < 60 && !ws; i++) { await sleep(300); try { ws = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t => t.type === 'page')?.webSocketDebuggerUrl } catch {} }
if (!ws) { console.error('Il browser non risponde'); await close(2) }
const sock = new WebSocket(ws); await new Promise(r => (sock.onopen = r))
let id = 0; const wait = {}
sock.onmessage = m => { const d = JSON.parse(m.data); if (d.id && wait[d.id]) { wait[d.id](d); delete wait[d.id] } }
export const send = (method, params = {}) => new Promise(r => { const i = ++id; wait[i] = r; sock.send(JSON.stringify({ id: i, method, params })) })
export const ev = async e => (await send('Runtime.evaluate', { expression: e, returnByValue: true, awaitPromise: true })).result?.result?.value
await send('Page.enable'); await send('Emulation.setFocusEmulationEnabled', { enabled: true })
